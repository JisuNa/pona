use gateway::{
    config::Config,
    gateway::{Gateway, route_locator},
    route_locator::RouteLocator,
};
use http_body_util::{BodyExt, Full};
use hyper::{
    Method, Request, Response,
    body::{Bytes, Incoming},
    server::conn::http1,
    service::service_fn,
};
use hyper_util::{
    client::legacy::Client,
    rt::{TokioExecutor, TokioIo},
};
use jsonwebtoken::{Algorithm, EncodingKey, Header, encode};
use rsa::{
    PrivateKey, PublicKey,
    pkcs1::EncodeRsaPrivateKey,
    pkcs8::{EncodePublicKey, LineEnding},
};
use serde_json::{Value, json};
use std::{
    convert::Infallible,
    io::{Read, Write},
    sync::{
        Arc, LazyLock,
        atomic::{AtomicUsize, Ordering},
    },
    time::{Duration, Instant, SystemTime, UNIX_EPOCH},
};
use tokio::net::TcpListener;

static KEY: LazyLock<PrivateKey> =
    LazyLock::new(|| PrivateKey::new(&mut rand::rng(), 2048).unwrap());
static OTHER_KEY: LazyLock<PrivateKey> =
    LazyLock::new(|| PrivateKey::new(&mut rand::rng(), 2048).unwrap());

async fn upstream() -> String {
    counted_upstream(Arc::default()).await
}

async fn counted_upstream(calls: Arc<AtomicUsize>) -> String {
    let listener = TcpListener::bind("127.0.0.1:0").await.unwrap();
    let url = format!("http://{}", listener.local_addr().unwrap());
    tokio::spawn(async move {
        loop {
            let (stream, _) = listener.accept().await.unwrap();
            let calls = calls.clone();
            tokio::spawn(http1::Builder::new().serve_connection(
                TokioIo::new(stream),
                service_fn(move |request: Request<Incoming>| {
                    calls.fetch_add(1, Ordering::SeqCst);
                    async move {
                    let member_id = request.headers().get("x-member-id").map(|v| v.to_str().unwrap().to_owned());
                    let authorization = request.headers().get("authorization").map(|v| v.to_str().unwrap().to_owned());
                    let idempotency_key = request.headers().get("idempotency-key").map(|v| v.to_str().unwrap().to_owned());
                    let path = request.uri().path_and_query().unwrap().as_str().to_owned();
                    let sent = request.into_body().collect().await.unwrap().to_bytes();
                    let mut body = json!({ "path": path, "memberId": member_id, "authorization": authorization, "body": String::from_utf8_lossy(&sent) });
                    if let Some(key) = idempotency_key {
                        body["idempotencyKey"] = key.into();
                    }
                    Ok::<_, Infallible>(Response::new(Full::new(Bytes::from(body.to_string()))))
                    }
                }),
            ));
        }
    });
    url
}

fn config(member_service_url: String, jwt_public_key: String) -> Config {
    Config {
        addr: String::new(),
        member_service_url,
        product_service_url: "http://127.0.0.1:1".into(),
        order_service_url: "http://127.0.0.1:1".into(),
        jwt_issuer: "issuer".into(),
        jwt_audience: "audience".into(),
        jwt_public_key,
    }
}

fn protected_route(member_service_url: &str) -> RouteLocator {
    RouteLocator::default().route(|r| {
        r.method(Method::GET)
            .path(&["/members/me"])
            .uri(member_service_url)
    })
}

async fn gateway(member_service_url: String) -> String {
    let routes = route_locator(
        &member_service_url,
        &member_service_url,
        &member_service_url,
    );
    gateway_with(member_service_url, routes).await
}

async fn protected_gateway(member_service_url: String) -> String {
    let routes = protected_route(&member_service_url);
    gateway_with(member_service_url, routes).await
}

async fn gateway_with(member_service_url: String, routes: RouteLocator) -> String {
    let listener = TcpListener::bind("127.0.0.1:0").await.unwrap();
    let url = format!("http://{}", listener.local_addr().unwrap());
    let pem = PublicKey::from(&*KEY)
        .to_public_key_pem(LineEnding::LF)
        .unwrap()
        .replace('\n', "\\n");
    let config = config(member_service_url, pem);
    tokio::spawn(Arc::new(Gateway::new(config, routes)).serve(listener, std::future::pending()));
    url
}

async fn send(method: &str, url: String, headers: &[(&str, &str)], body: &str) -> (u16, Value) {
    let response = request(method, url, headers, body).await;
    let status = response.status().as_u16();
    let bytes = response.into_body().collect().await.unwrap().to_bytes();
    (status, serde_json::from_slice(&bytes).unwrap())
}

async fn request(
    method: &str,
    url: String,
    headers: &[(&str, &str)],
    body: &str,
) -> Response<Incoming> {
    let mut request = Request::builder().method(method).uri(url);
    for (name, value) in headers {
        request = request.header(*name, *value);
    }
    let client = Client::builder(TokioExecutor::new()).build_http();
    client
        .request(
            request
                .body(Full::new(Bytes::from(body.to_owned())))
                .unwrap(),
        )
        .await
        .unwrap()
}

fn token(audience: &str, expires_in: i64, key: &PrivateKey) -> String {
    let now = SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .unwrap()
        .as_secs() as i64;
    let header = Header::new(Algorithm::RS256);
    let claims = json!({ "sub": "7", "iss": "issuer", "aud": audience, "exp": now + expires_in });
    let key = EncodingKey::from_rsa_der(key.to_pkcs1_der().unwrap().as_bytes());
    format!("Bearer {}", encode(&header, &claims, &key).unwrap())
}

#[tokio::test]
async fn public_route_is_forwarded_with_body_and_without_spoofed_member_id() {
    let url = gateway(upstream().await).await;
    let (status, body) = send(
        "POST",
        format!("{url}/members"),
        &[("x-member-id", "1")],
        "payload",
    )
    .await;
    assert_eq!(status, 200);
    assert_eq!(
        body,
        json!({ "path": "/members", "memberId": null, "authorization": null, "body": "payload" })
    );
}

#[tokio::test]
async fn valid_token_replaces_spoofed_member_id() {
    let url = protected_gateway(upstream().await).await;
    let authorization = token("audience", 600, &KEY);
    let headers = [
        ("authorization", authorization.as_str()),
        ("x-member-id", "1"),
        ("connection", "x-member-id"),
    ];
    let (status, body) = send("GET", format!("{url}/members/me"), &headers, "").await;
    assert_eq!(status, 200);
    assert_eq!(body["memberId"], "7");
    assert_eq!(body["authorization"], Value::Null);
}

#[tokio::test]
async fn production_routes_are_only_declared_routes() {
    let calls = Arc::new(AtomicUsize::new(0));
    let url = gateway(counted_upstream(calls.clone()).await).await;
    let authorization = token("audience", 600, &KEY);
    let headers = [("authorization", authorization.as_str())];
    for (method, path) in [
        ("GET", "/members"),
        ("GET", "/members/me/"),
        ("GET", "/members/me/withdraw"),
        ("POST", "/members/me/withdraw/"),
        ("GET", "/auth/x"),
        ("POST", "/auth/x"),
        ("POST", "/members/me"),
        ("GET", "/auth/login"),
        ("GET", "/auth/refresh"),
        ("GET", "/categories/"),
        ("GET", "/categories/1"),
        ("POST", "/categories"),
        ("GET", "/categories//products"),
        ("GET", "/categories/1/products/"),
        ("GET", "/brands/"),
        ("GET", "/brands/1"),
        ("POST", "/brands"),
        ("GET", "/brands//products"),
        ("GET", "/brands/1/products/"),
        ("GET", "/products"),
        ("POST", "/products"),
        ("POST", "/products/search"),
        ("GET", "/products/search/"),
        ("GET", "/admin/products"),
        ("POST", "/admin/categories"),
        ("PATCH", "/admin/skus/1"),
        ("GET", "/products/"),
        ("GET", "/products/1/"),
        ("GET", "/products/1/anything"),
        ("PUT", "/orders"),
        ("GET", "/orders/"),
        ("POST", "/orders/1"),
        ("DELETE", "/orders/1"),
        ("GET", "/orders/1/"),
        ("GET", "/orders/1/anything"),
        ("POST", "/internal/orders/1/decrease"),
    ] {
        let (status, body) = send(method, format!("{url}{path}"), &headers, "").await;
        assert_eq!(
            (status, &body["code"]),
            (404, &json!("NOT_FOUND")),
            "{method} {path}"
        );
    }
    assert_eq!(calls.load(Ordering::SeqCst), 0);

    let (status, _) = send("POST", format!("{url}/members"), &headers, "").await;
    assert_eq!(status, 200);
    assert_eq!(calls.load(Ordering::SeqCst), 1);
}

#[tokio::test]
async fn product_routes_are_forwarded_to_product_service_without_token() {
    let member_calls = Arc::new(AtomicUsize::new(0));
    let product_calls = Arc::new(AtomicUsize::new(0));
    let member = counted_upstream(member_calls.clone()).await;
    let product = counted_upstream(product_calls.clone()).await;
    let routes = route_locator(&member, &product, "http://127.0.0.1:1");
    let url = gateway_with(member, routes).await;
    for path in [
        "/categories",
        "/categories/1/products",
        "/brands",
        "/brands/1/products?sort=LATEST&page=0&size=20",
        "/products/search?keyword=%EA%B0%80&page=1",
        "/products/1",
    ] {
        let (status, body) = send("GET", format!("{url}{path}"), &[("x-member-id", "1")], "").await;
        assert_eq!(status, 200, "{path}");
        assert_eq!(body["path"], path);
        assert_eq!(body["memberId"], Value::Null, "{path}");
    }
    assert_eq!(product_calls.load(Ordering::SeqCst), 6);
    assert_eq!(member_calls.load(Ordering::SeqCst), 0);
}

#[tokio::test]
async fn member_me_routes_are_forwarded_to_member_service_only_with_token() {
    let member_calls = Arc::new(AtomicUsize::new(0));
    let product_calls = Arc::new(AtomicUsize::new(0));
    let member = counted_upstream(member_calls.clone()).await;
    let product = counted_upstream(product_calls.clone()).await;
    let routes = route_locator(&member, &product, "http://127.0.0.1:1");
    let url = gateway_with(member, routes).await;
    let authorization = token("audience", 600, &KEY);
    let headers = [
        ("authorization", authorization.as_str()),
        ("x-member-id", "1"),
    ];
    for (method, path, payload) in [
        ("GET", "/members/me", ""),
        ("POST", "/members/me/withdraw", "payload"),
    ] {
        let (status, body) = send(method, format!("{url}{path}"), &[], payload).await;
        assert_eq!(
            (status, &body["code"]),
            (401, &json!("UNAUTHORIZED")),
            "{method} {path}"
        );
        let (status, body) = send(method, format!("{url}{path}"), &headers, payload).await;
        assert_eq!(status, 200, "{method} {path}");
        assert_eq!(
            body,
            json!({ "path": path, "memberId": "7", "authorization": null, "body": payload })
        );
    }
    assert_eq!(member_calls.load(Ordering::SeqCst), 2);
    assert_eq!(product_calls.load(Ordering::SeqCst), 0);
}

#[tokio::test]
async fn order_routes_are_forwarded_to_order_service_only_with_token() {
    let other_calls = Arc::new(AtomicUsize::new(0));
    let order_calls = Arc::new(AtomicUsize::new(0));
    let other = counted_upstream(other_calls.clone()).await;
    let order = counted_upstream(order_calls.clone()).await;
    let routes = route_locator(&other, &other, &order);
    let url = gateway_with(other, routes).await;
    let authorization = token("audience", 600, &KEY);
    let headers = [
        ("authorization", authorization.as_str()),
        ("x-member-id", "1"),
        ("idempotency-key", "key"),
    ];
    let requests = [
        ("POST", "/orders", "payload"),
        ("GET", "/orders?from=2026-12-01&page=1&size=2", ""),
        ("GET", "/orders/1", ""),
    ];
    for (method, path, payload) in requests {
        let (status, body) = send(method, format!("{url}{path}"), &headers[1..], payload).await;
        assert_eq!(
            (status, &body["code"]),
            (401, &json!("UNAUTHORIZED")),
            "{method} {path}"
        );
    }
    assert_eq!(order_calls.load(Ordering::SeqCst), 0);
    for (method, path, payload) in requests {
        let (status, body) = send(method, format!("{url}{path}"), &headers, payload).await;
        assert_eq!(status, 200, "{method} {path}");
        assert_eq!(
            body,
            json!({ "path": path, "memberId": "7", "authorization": null, "body": payload, "idempotencyKey": "key" })
        );
    }
    assert_eq!(order_calls.load(Ordering::SeqCst), 3);
    assert_eq!(other_calls.load(Ordering::SeqCst), 0);
}

#[tokio::test]
async fn missing_or_invalid_token_is_rejected() {
    let url = protected_gateway(upstream().await).await;
    let invalid = [
        token("other", 600, &KEY),
        token("audience", -600, &KEY),
        token("audience", 600, &OTHER_KEY),
    ];
    for authorization in invalid
        .iter()
        .map(String::as_str)
        .chain(["", "Bearer garbage"])
    {
        let response = request(
            "GET",
            format!("{url}/members/me"),
            &[("authorization", authorization)],
            "",
        )
        .await;
        assert_eq!(response.status(), 401, "{authorization}");
        assert_eq!(
            response.headers()["www-authenticate"],
            "Bearer",
            "{authorization}"
        );
        let bytes = response.into_body().collect().await.unwrap().to_bytes();
        let body: Value = serde_json::from_slice(&bytes).unwrap();
        assert_eq!(body["code"], "UNAUTHORIZED", "{authorization}");
    }
}

#[tokio::test]
async fn login_is_forwarded_without_token() {
    let url = gateway(upstream().await).await;
    let (status, body) = send("POST", format!("{url}/auth/login"), &[], "payload").await;
    assert_eq!(status, 200);
    assert_eq!(
        body,
        json!({ "path": "/auth/login", "memberId": null, "authorization": null, "body": "payload" })
    );
}

#[tokio::test]
async fn refresh_token_is_rejected_as_access_token() {
    let url = protected_gateway(upstream().await).await;
    let authorization = token("audience-refresh", 600, &KEY);
    let (status, body) = send(
        "GET",
        format!("{url}/members/me"),
        &[("authorization", &authorization)],
        "",
    )
    .await;
    assert_eq!((status, &body["code"]), (401, &json!("UNAUTHORIZED")));
}

#[tokio::test]
async fn refresh_is_public_only_for_post() {
    let url = gateway(upstream().await).await;
    let (status, body) = send("POST", format!("{url}/auth/refresh"), &[], "payload").await;
    assert_eq!(status, 200);
    assert_eq!(
        body,
        json!({ "path": "/auth/refresh", "memberId": null, "authorization": null, "body": "payload" })
    );
    let (status, body) = send("GET", format!("{url}/auth/refresh"), &[], "").await;
    assert_eq!((status, &body["code"]), (401, &json!("UNAUTHORIZED")));
}

#[tokio::test]
async fn only_exact_public_routes_skip_authentication() {
    let url = gateway(upstream().await).await;
    for (method, path, expected) in [
        ("POST", "/auth/refresh", 200),
        ("POST", "/auth/refresh?x=1", 200),
        ("POST", "/members/open", 401),
        ("GET", "/auth/login", 401),
        ("POST", "/auth/login/", 401),
        ("POST", "/AUTH/LOGIN", 401),
        ("POST", "/auth/login/x", 401),
        ("GET", "/unknown", 401),
        ("POST", "/auth/%6Cogin", 404),
        ("GET", "/categories", 200),
        ("GET", "/categories/", 401),
        ("GET", "/categories/1", 401),
        ("POST", "/categories", 401),
        ("GET", "/categories/1/products", 200),
        ("GET", "/categories/1/products?page=1", 200),
        ("GET", "/categories/1/products/", 401),
        ("GET", "/categories//products", 404),
        ("GET", "/brands", 200),
        ("GET", "/brands/", 401),
        ("GET", "/brands/1", 401),
        ("POST", "/brands", 401),
        ("GET", "/brands/1/products", 200),
        ("GET", "/brands/1/products?page=1", 200),
        ("GET", "/brands/1/products/", 401),
        ("POST", "/brands/1/products", 401),
        ("GET", "/brands//products", 404),
        ("GET", "/products", 401),
        ("GET", "/products?page=1", 401),
        ("GET", "/products/search", 200),
        ("GET", "/products/search?keyword=%EA%B0%80", 200),
        ("GET", "/products/search/", 401),
        ("POST", "/products/search", 401),
        ("GET", "/admin/products", 401),
        ("GET", "/products/1", 200),
        ("GET", "/products/", 401),
        ("GET", "/products/1/", 401),
        ("GET", "/products/1/anything", 401),
        ("GET", "/products//1", 404),
        ("POST", "/products", 401),
        ("POST", "/products/1", 401),
    ] {
        let (status, _) = send(method, format!("{url}{path}"), &[], "").await;
        assert_eq!(status, expected, "{method} {path}");
    }
}

#[tokio::test]
async fn public_route_ignores_invalid_authorization() {
    let url = gateway(upstream().await).await;
    let valid = token("audience", 600, &KEY);
    let expired = token("audience", -600, &KEY);
    for authorization in [valid.as_str(), expired.as_str(), "Bearer garbage"] {
        let (status, body) = send(
            "POST",
            format!("{url}/auth/refresh"),
            &[("authorization", authorization)],
            "",
        )
        .await;
        assert_eq!(status, 200, "{authorization}");
        assert_eq!(body["memberId"], Value::Null, "{authorization}");
        assert_eq!(body["authorization"], Value::Null, "{authorization}");
    }
}

#[tokio::test]
async fn unreachable_upstream_is_bad_gateway() {
    let url = gateway("http://127.0.0.1:1".into()).await;
    let (status, body) = send("POST", format!("{url}/members"), &[], "").await;
    assert_eq!((status, &body["code"]), (502, &json!("BAD_GATEWAY")));
    let url = protected_gateway("http://127.0.0.1:1".into()).await;
    let authorization = token("audience", 600, &KEY);
    let (status, _) = send(
        "GET",
        format!("{url}/members/me"),
        &[("authorization", &authorization)],
        "",
    )
    .await;
    assert_eq!(status, 502);
}

#[tokio::test]
async fn ambiguous_paths_are_not_forwarded() {
    let url = gateway(upstream().await).await;
    let authorization = token("audience", 600, &KEY);
    for path in [
        "/members/../x",
        "/auth/./x",
        "/members/%2E%2e/x",
        "/members/..%2fx",
        "/members/%5c..",
        "/members/..;/x",
        "/auth/%6Cogin",
        "/auth//login",
    ] {
        let headers = [("authorization", authorization.as_str())];
        let (status, body) = send("GET", format!("{url}{path}"), &headers, "").await;
        assert_eq!(
            (status, &body["code"]),
            (404, &json!("NOT_FOUND")),
            "{path}"
        );
    }
}

#[tokio::test]
async fn connect_is_not_forwarded() {
    let url = gateway(upstream().await).await;
    let authorization = token("audience", 600, &KEY);
    let request = format!(
        "CONNECT /members/me?q=1 HTTP/1.1\r\nHost: x\r\nAuthorization: {authorization}\r\nConnection: close\r\n\r\n"
    );
    let addr = url.trim_start_matches("http://").to_owned();
    let response = tokio::task::spawn_blocking(move || {
        let mut stream = std::net::TcpStream::connect(addr).unwrap();
        stream.write_all(request.as_bytes()).unwrap();
        let mut response = String::new();
        stream.read_to_string(&mut response).unwrap();
        response
    })
    .await
    .unwrap();
    assert!(response.starts_with("HTTP/1.1 404"), "{response}");
    assert!(response.contains(r#""code":"NOT_FOUND""#), "{response}");
}

#[tokio::test]
async fn duplicate_authorization_is_rejected_only_on_protected_routes() {
    let authorization = token("audience", 600, &KEY);
    let headers = [
        ("authorization", authorization.as_str()),
        ("authorization", authorization.as_str()),
    ];
    let url = protected_gateway(upstream().await).await;
    let (status, body) = send("GET", format!("{url}/members/me"), &headers, "").await;
    assert_eq!((status, &body["code"]), (401, &json!("UNAUTHORIZED")));

    let url = gateway(upstream().await).await;
    let (status, body) = send("POST", format!("{url}/auth/login"), &headers, "").await;
    assert_eq!(status, 200);
    assert_eq!(body["authorization"], Value::Null);
}

#[tokio::test]
async fn slow_upstream_is_gateway_timeout() {
    let listener = TcpListener::bind("127.0.0.1:0").await.unwrap();
    let upstream = format!("http://{}", listener.local_addr().unwrap());
    tokio::spawn(async move {
        loop {
            let (stream, _) = listener.accept().await.unwrap();
            tokio::spawn(async move {
                let _stream = stream;
                std::future::pending::<()>().await;
            });
        }
    });
    let url = protected_gateway(upstream).await;
    let authorization = token("audience", 600, &KEY);
    let started = Instant::now();
    let (status, body) = tokio::time::timeout(
        Duration::from_secs(20),
        send(
            "GET",
            format!("{url}/members/me"),
            &[("authorization", &authorization)],
            "",
        ),
    )
    .await
    .unwrap();
    assert_eq!((status, &body["code"]), (504, &json!("GATEWAY_TIMEOUT")));
    assert!(started.elapsed() >= Duration::from_secs(10));
}

#[test]
#[should_panic(expected = "JWT_PUBLIC_KEY")]
fn private_key_is_rejected_at_startup() {
    let pem = KEY.to_pkcs1_pem(LineEnding::LF).unwrap().to_string();
    Gateway::new(
        config("http://127.0.0.1:1".into(), pem),
        RouteLocator::default(),
    );
}

#[test]
#[should_panic(expected = "JWT_PUBLIC_KEY")]
fn malformed_public_key_is_rejected_at_startup() {
    let pem = "-----BEGIN PUBLIC KEY-----\\ngarbage\\n-----END PUBLIC KEY-----".to_owned();
    Gateway::new(
        config("http://127.0.0.1:1".into(), pem),
        RouteLocator::default(),
    );
}
