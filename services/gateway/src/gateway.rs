use crate::{claims::Claims, config::Config, error::error, jwks::Jwks, rate_limiter::RateLimiter};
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
};
use jsonwebtoken::{Algorithm, Validation, decode, decode_header};
use std::{
    convert::Infallible,
    net::IpAddr,
    sync::Arc,
    time::{Duration, Instant},
};
use tokio::net::TcpListener;
use tracing::{info, warn};

const MEMBER_ID: HeaderName = HeaderName::from_static("x-member-id");
const UPSTREAM_TIMEOUT: Duration = Duration::from_secs(10);

pub struct Gateway {
    upstream: String,
    client: Client<HttpConnector, Incoming>,
    jwks: Jwks,
    validation: Validation,
    rate_limiter: RateLimiter,
    public_routes: Vec<(Method, String)>,
}

impl Gateway {
    pub fn new(config: Config) -> Self {
        let jwks_uri: Uri = format!("{}/.well-known/jwks.json", config.member_service_url)
            .parse()
            .expect("MEMBER_SERVICE_URL 형식이 올바르지 않습니다");
        assert_eq!(
            jwks_uri.scheme_str(),
            Some("http"),
            "MEMBER_SERVICE_URL 은 http:// 로 시작해야 합니다"
        );
        let mut validation = Validation::new(Algorithm::RS256);
        validation.set_issuer(&[config.jwt_issuer]);
        validation.set_audience(&[config.jwt_audience]);
        validation.set_required_spec_claims(&["exp", "iss", "aud", "sub"]);
        Self {
            upstream: config.member_service_url,
            client: Client::builder(TokioExecutor::new()).build_http(),
            jwks: Jwks::new(jwks_uri),
            validation,
            rate_limiter: RateLimiter::new(config.rate_limit, config.rate_window),
            public_routes: parse_public_routes(&config.public_routes)
                .unwrap_or_else(|reason| panic!("PUBLIC_ROUTES: {reason}")),
        }
    }

    pub async fn serve(self: Arc<Self>, listener: TcpListener) {
        loop {
            let (stream, peer) = match listener.accept().await {
                Ok(accepted) => accepted,
                Err(error) => {
                    warn!(error = %error, "accept failed");
                    tokio::time::sleep(Duration::from_millis(100)).await;
                    continue;
                }
            };
            let gateway = self.clone();
            tokio::spawn(async move {
                let service = service_fn(move |request| {
                    let gateway = gateway.clone();
                    async move {
                        let started = Instant::now();
                        let method = request.method().clone();
                        let path = request.uri().path().to_owned();
                        let response = gateway.handle(request, peer.ip()).await;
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
                if let Err(error) = http1::Builder::new()
                    .timer(TokioTimer::new())
                    .serve_connection(TokioIo::new(stream), service)
                    .await
                {
                    warn!(error = %error, peer = %peer.ip(), "connection failed");
                }
            });
        }
    }

    async fn handle(
        &self,
        mut request: Request<Incoming>,
        ip: IpAddr,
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
        let public = self
            .public_routes
            .iter()
            .any(|(method, public_path)| request.method() == method && path == public_path);
        if public {
            if let Err(retry_after) = self.rate_limiter.check(ip) {
                let mut response = error(
                    StatusCode::TOO_MANY_REQUESTS,
                    "TOO_MANY_REQUESTS",
                    "요청이 너무 많습니다",
                );
                response
                    .headers_mut()
                    .insert(header::RETRY_AFTER, retry_after.into());
                return response;
            }
        } else {
            match self.authenticate(request.headers()).await {
                Ok(member_id) => {
                    request.headers_mut().insert(MEMBER_ID, member_id);
                }
                Err(response) => return response,
            }
            let path = request.uri().path();
            if !is_routed(path) {
                return error(
                    StatusCode::NOT_FOUND,
                    "NOT_FOUND",
                    "존재하지 않는 경로입니다",
                );
            }
        }
        self.forward(request).await
    }

    async fn authenticate(
        &self,
        headers: &HeaderMap,
    ) -> Result<HeaderValue, Response<BoxBody<Bytes, hyper::Error>>> {
        let unauthorized = || {
            error(
                StatusCode::UNAUTHORIZED,
                "UNAUTHORIZED",
                "인증이 필요합니다",
            )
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
        let kid = decode_header(token)
            .ok()
            .and_then(|h| h.kid)
            .ok_or_else(unauthorized)?;
        let key = self
            .jwks
            .key(&kid)
            .await
            .map_err(|()| {
                error(
                    StatusCode::BAD_GATEWAY,
                    "BAD_GATEWAY",
                    "인증 키를 가져올 수 없습니다",
                )
            })?
            .ok_or_else(unauthorized)?;
        let claims = decode::<Claims>(token, &key, &self.validation)
            .map_err(|_| unauthorized())?
            .claims;
        HeaderValue::from_str(&claims.sub).map_err(|_| unauthorized())
    }

    async fn forward(
        &self,
        mut request: Request<Incoming>,
    ) -> Response<BoxBody<Bytes, hyper::Error>> {
        let path = request.uri().path_and_query().map_or("/", |p| p.as_str());
        let Ok(uri) = format!("{}{path}", self.upstream).parse() else {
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

fn parse_public_routes(value: &str) -> Result<Vec<(Method, String)>, String> {
    value
        .split(',')
        .map(|entry| {
            let (method, path) = entry
                .split_once(':')
                .ok_or_else(|| format!("'{entry}' 는 METHOD:/path 형식이 아닙니다"))?;
            let method = [
                Method::GET,
                Method::HEAD,
                Method::POST,
                Method::PUT,
                Method::PATCH,
                Method::DELETE,
                Method::OPTIONS,
            ]
            .into_iter()
            .find(|known| known.as_str() == method)
            .ok_or_else(|| format!("'{entry}' 의 메서드를 지원하지 않습니다 (대문자만 허용)"))?;
            let literal = path
                .bytes()
                .all(|byte| byte.is_ascii_alphanumeric() || b"/-._~".contains(&byte));
            if !literal || is_ambiguous(path) || !is_routed(path) {
                return Err(format!(
                    "'{entry}' 의 경로는 라우팅되는 고정 경로여야 합니다 (와일드카드 불가)"
                ));
            }
            Ok((method, path.to_owned()))
        })
        .collect()
}

fn is_routed(path: &str) -> bool {
    path == "/members" || path.starts_with("/members/") || path.starts_with("/auth/")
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

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn parses_public_routes() {
        assert_eq!(
            parse_public_routes("POST:/members,GET:/auth/x-y_z.~1,POST:/members").unwrap(),
            vec![
                (Method::POST, "/members".to_owned()),
                (Method::GET, "/auth/x-y_z.~1".to_owned()),
                (Method::POST, "/members".to_owned()),
            ]
        );
    }

    #[test]
    fn rejects_invalid_public_routes() {
        for value in [
            "",
            "POST",
            "POST:/members,",
            "post:/members",
            "*:/members",
            "CONNECT:/members",
            " POST:/members",
            "POST:/members ",
            "POST: /members",
            "\"POST:/members\"",
            "POST:'/members'",
            "POST:/members/*",
            "POST:/members/{id}",
            "POST:/members?x=1",
            "POST:/auth/%6Cogin",
            "POST:/auth//login",
            "POST:/members/../x",
            "GET:/actuator/health",
            "GET:/membersx",
            "GET:",
        ] {
            assert!(parse_public_routes(value).is_err(), "{value}");
        }
    }
}
