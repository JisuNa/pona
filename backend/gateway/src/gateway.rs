use crate::{
    claims::Claims, config::Config, error::error, route_locator::RouteLocator,
    security_web_filter_chain::SecurityWebFilterChain,
};
use http_body_util::{BodyExt, combinators::BoxBody};
use hyper::{
    HeaderMap, Method, Request, Response, StatusCode, Uri,
    body::{Bytes, Incoming},
    header::{self, HeaderName, HeaderValue},
    server::conn::http1,
    service::service_fn,
};
use hyper_util::{
    client::legacy::{Client, connect::HttpConnector},
    rt::{TokioExecutor, TokioIo, TokioTimer},
    server::graceful::GracefulShutdown,
};
use jsonwebtoken::{Algorithm, DecodingKey, Validation, decode};
use std::{
    convert::Infallible,
    sync::Arc,
    time::{Duration, Instant},
};
use tokio::net::TcpListener;
use tracing::{info, warn};

const MEMBER_ID: HeaderName = HeaderName::from_static("x-member-id");
const UPSTREAM_TIMEOUT: Duration = Duration::from_secs(10);

pub struct Gateway {
    security: SecurityWebFilterChain,
    routes: RouteLocator,
    client: Client<HttpConnector, Incoming>,
    key: DecodingKey,
    validation: Validation,
}

impl Gateway {
    pub fn new(config: Config, routes: RouteLocator) -> Self {
        for (name, url) in [
            ("MEMBER_SERVICE_URL", &config.member_service_url),
            ("PRODUCT_SERVICE_URL", &config.product_service_url),
            ("ORDER_SERVICE_URL", &config.order_service_url),
        ] {
            let upstream: Uri = url
                .parse()
                .unwrap_or_else(|e| panic!("{name} 형식이 올바르지 않습니다: {e}"));
            assert_eq!(
                upstream.scheme_str(),
                Some("http"),
                "{name} 은 http:// 로 시작해야 합니다"
            );
        }
        let pem = config.jwt_public_key.replace("\\n", "\n");
        assert!(
            [
                "-----BEGIN PUBLIC KEY-----",
                "-----BEGIN RSA PUBLIC KEY-----"
            ]
            .iter()
            .any(|begin| pem.trim_start().starts_with(begin)),
            "JWT_PUBLIC_KEY 는 RSA 공개키 PEM 이어야 합니다"
        );
        let key = DecodingKey::from_rsa_pem(pem.as_bytes())
            .expect("JWT_PUBLIC_KEY 를 RSA 공개키로 읽을 수 없습니다");
        let mut validation = Validation::new(Algorithm::RS256);
        validation.set_issuer(&[config.jwt_issuer]);
        validation.set_audience(&[config.jwt_audience]);
        validation.set_required_spec_claims(&["exp", "iss", "aud", "sub"]);
        Self {
            security: security_web_filter_chain(),
            routes,
            client: Client::builder(TokioExecutor::new()).build_http(),
            key,
            validation,
        }
    }

    pub async fn serve(self: Arc<Self>, listener: TcpListener, shutdown: impl Future<Output = ()>) {
        let graceful = GracefulShutdown::new();
        tokio::pin!(shutdown);
        loop {
            let accepted = tokio::select! {
                accepted = listener.accept() => accepted,
                () = &mut shutdown => break,
            };
            let (stream, peer) = match accepted {
                Ok(accepted) => accepted,
                Err(error) => {
                    warn!(error = %error, "accept failed");
                    tokio::time::sleep(Duration::from_millis(100)).await;
                    continue;
                }
            };
            let gateway = self.clone();
            let service = service_fn(move |request| {
                let gateway = gateway.clone();
                async move {
                    let started = Instant::now();
                    let method = request.method().clone();
                    let path = request.uri().path().to_owned();
                    let response = gateway.handle(request).await;
                    info!(
                        method = %method,
                        path = %path,
                        status = response.status().as_u16(),
                        duration_ms = started.elapsed().as_millis(),
                        peer = %peer.ip(),
                        "access"
                    );
                    Ok::<_, Infallible>(response)
                }
            });
            let connection = graceful.watch(
                http1::Builder::new()
                    .timer(TokioTimer::new())
                    .serve_connection(TokioIo::new(stream), service),
            );
            tokio::spawn(async move {
                if let Err(error) = connection.await {
                    warn!(error = %error, peer = %peer.ip(), "connection failed");
                }
            });
        }
        drop(listener);
        graceful.shutdown().await;
    }

    async fn handle(
        &self,
        mut request: Request<Incoming>,
    ) -> Response<BoxBody<Bytes, hyper::Error>> {
        request.headers_mut().remove(MEMBER_ID);
        let path = request.uri().path();
        if request.method() == Method::CONNECT || is_ambiguous(path) {
            return error(
                StatusCode::NOT_FOUND,
                "NOT_FOUND",
                "존재하지 않는 경로입니다",
            );
        }
        if self
            .security
            .requires_authentication(request.method(), path)
        {
            match self.authenticate(request.headers()).await {
                Ok(member_id) => {
                    request.headers_mut().insert(MEMBER_ID, member_id);
                }
                Err(response) => return response,
            }
        }
        let Some(route) = self
            .routes
            .lookup_route(request.method(), request.uri().path())
        else {
            return error(
                StatusCode::NOT_FOUND,
                "NOT_FOUND",
                "존재하지 않는 경로입니다",
            );
        };
        self.forward(request, &route.uri).await
    }

    async fn authenticate(
        &self,
        headers: &HeaderMap,
    ) -> Result<HeaderValue, Response<BoxBody<Bytes, hyper::Error>>> {
        let unauthorized = || {
            let mut response = error(
                StatusCode::UNAUTHORIZED,
                "UNAUTHORIZED",
                "인증이 필요합니다",
            );
            response
                .headers_mut()
                .insert(header::WWW_AUTHENTICATE, HeaderValue::from_static("Bearer"));
            response
        };
        if headers.get_all(header::AUTHORIZATION).iter().count() > 1 {
            return Err(unauthorized());
        }
        let token = headers
            .get(header::AUTHORIZATION)
            .and_then(|value| value.to_str().ok())
            .and_then(|value| value.split_once(' '))
            .filter(|(scheme, _)| scheme.eq_ignore_ascii_case("bearer"))
            .map(|(_, token)| token)
            .ok_or_else(unauthorized)?;
        let claims = decode::<Claims>(token, &self.key, &self.validation)
            .map_err(|_| unauthorized())?
            .claims;
        HeaderValue::from_str(&claims.sub).map_err(|_| unauthorized())
    }

    async fn forward(
        &self,
        mut request: Request<Incoming>,
        upstream: &str,
    ) -> Response<BoxBody<Bytes, hyper::Error>> {
        let path = request.uri().path_and_query().map_or("/", |p| p.as_str());
        let Ok(uri) = format!("{upstream}{path}").parse() else {
            return error(
                StatusCode::NOT_FOUND,
                "NOT_FOUND",
                "존재하지 않는 경로입니다",
            );
        };
        *request.uri_mut() = uri;
        remove_hop_by_hop(request.headers_mut());
        request.headers_mut().remove(header::HOST);
        request.headers_mut().remove(header::AUTHORIZATION);
        let Ok(result) = tokio::time::timeout(UPSTREAM_TIMEOUT, self.client.request(request)).await
        else {
            warn!(timeout = ?UPSTREAM_TIMEOUT, "upstream response timed out");
            return error(
                StatusCode::GATEWAY_TIMEOUT,
                "GATEWAY_TIMEOUT",
                "서비스 응답 시간이 초과되었습니다",
            );
        };
        match result {
            Ok(mut response) => {
                remove_hop_by_hop(response.headers_mut());
                response.map(|body| body.boxed())
            }
            Err(cause) => {
                warn!(error = ?cause, "upstream request failed");
                error(
                    StatusCode::BAD_GATEWAY,
                    "BAD_GATEWAY",
                    "서비스에 연결할 수 없습니다",
                )
            }
        }
    }
}

fn security_web_filter_chain() -> SecurityWebFilterChain {
    SecurityWebFilterChain::default()
        .path_matchers(Method::POST, &["/members", "/auth/login", "/auth/refresh"])
        .permit_all()
        .path_matchers(
            Method::GET,
            &[
                "/categories",
                "/categories/{categoryId}/products",
                "/brands",
                "/brands/{brandId}/products",
                "/products/search",
                "/products/{productId}",
            ],
        )
        .permit_all()
        .any_exchange()
        .authenticated()
}

pub fn route_locator(
    member_service_url: &str,
    product_service_url: &str,
    order_service_url: &str,
) -> RouteLocator {
    RouteLocator::default()
        .route(|r| {
            r.method(Method::POST)
                .path(&["/members", "/auth/login", "/auth/refresh"])
                .uri(member_service_url)
        })
        .route(|r| {
            r.method(Method::GET)
                .path(&["/members/me"])
                .uri(member_service_url)
        })
        .route(|r| {
            r.method(Method::POST)
                .path(&["/members/me/withdraw"])
                .uri(member_service_url)
        })
        .route(|r| {
            r.method(Method::GET)
                .path(&[
                    "/categories",
                    "/categories/{categoryId}/products",
                    "/brands",
                    "/brands/{brandId}/products",
                    "/products/search",
                    "/products/{productId}",
                ])
                .uri(product_service_url)
        })
        .route(|r| {
            r.method(Method::POST)
                .path(&["/orders"])
                .uri(order_service_url)
        })
        .route(|r| {
            r.method(Method::GET)
                .path(&["/orders", "/orders/{orderId}"])
                .uri(order_service_url)
        })
}

fn is_ambiguous(path: &str) -> bool {
    path.contains(['%', '\\', ';'])
        || path.contains("//")
        || path
            .split('/')
            .any(|segment| segment == "." || segment == "..")
}

fn remove_hop_by_hop(headers: &mut HeaderMap) {
    let listed: Vec<HeaderName> = headers
        .get_all(header::CONNECTION)
        .iter()
        .filter_map(|value| value.to_str().ok())
        .flat_map(|value| value.split(','))
        .filter_map(|name| name.trim().parse().ok())
        .filter(|name| *name != MEMBER_ID)
        .collect();
    for name in listed {
        headers.remove(name);
    }
    for name in [
        "connection",
        "keep-alive",
        "proxy-authenticate",
        "proxy-authorization",
        "te",
        "trailer",
        "transfer-encoding",
        "upgrade",
    ] {
        headers.remove(name);
    }
}
