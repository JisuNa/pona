use base64::{Engine, engine::general_purpose::URL_SAFE_NO_PAD};
use gateway::{config::Config, gateway::Gateway};
use http_body_util::{BodyExt, Full};
use hyper::{Request, Response, body::Bytes, server::conn::http1, service::service_fn};
use hyper_util::{
    client::legacy::Client,
    rt::{TokioExecutor, TokioIo},
};
use jsonwebtoken::{Algorithm, EncodingKey, Header, encode};
use rsa::{PrivateKey, pkcs1::EncodeRsaPrivateKey, traits::PublicKeyParts};
use serde_json::{Value, json};
use std::{
    convert::Infallible,
    io::{Read, Write},
    sync::{Arc, LazyLock},
    time::{Duration, Instant, SystemTime, UNIX_EPOCH},
};
use tokio::net::TcpListener;

static KEY: LazyLock<PrivateKey> =
    LazyLock::new(|| PrivateKey::new(&mut rand::rng(), 2048).unwrap());

async fn upstream() -> String {
    let listener = TcpListener::bind("127.0.0.1:0").await.unwrap();
    let url = format!("http://{}", listener.local_addr().unwrap());
    tokio::spawn(async move {
        loop {
            let (stream, _) = listener.accept().await.unwrap();
            tokio::spawn(http1::Builder::new().serve_connection(
                TokioIo::new(stream),
                service_fn(|request: Request<hyper::body::Incoming>| async move {
                    let body = if request.uri().path() == "/.well-known/jwks.json" {
                        let encode = |bytes: Box<[u8]>| URL_SAFE_NO_PAD.encode(bytes);
                        json!({ "keys": [{
                            "kty": "RSA",
                            "kid": "test",
                            "n": encode(KEY.n().to_be_bytes_trimmed_vartime()),
                            "e": encode(KEY.e().to_be_bytes_trimmed_vartime()),
                        }] })
                    } else {
                        let member_id = request.headers().get("x-member-id").map(|v| v.to_str().unwrap().to_owned());
                        let authorization = request.headers().get("authorization").map(|v| v.to_str().unwrap().to_owned());
                        let path = request.uri().path().to_owned();
                        let sent = request.into_body().collect().await.unwrap().to_bytes();
                        json!({ "path": path, "memberId": member_id, "authorization": authorization, "body": String::from_utf8_lossy(&sent) })
                    };
                    Ok::<_, Infallible>(Response::new(Full::new(Bytes::from(body.to_string()))))
                }),
            ));
        }
    });
    url
}

async fn gateway(member_service_url: String, rate_limit: u32) -> String {
    let listener = TcpListener::bind("127.0.0.1:0").await.unwrap();
    let url = format!("http://{}", listener.local_addr().unwrap());
    let config = Config {
        addr: String::new(),
        member_service_url,
        jwt_issuer: "issuer".into(),
        jwt_audience: "audience".into(),
        public_routes: "POST:/members,POST:/auth/login,POST:/auth/refresh,GET:/members/open".into(),
        rate_limit,
        rate_window: Duration::from_secs(60),
    };
    tokio::spawn(Arc::new(Gateway::new(config)).serve(listener));
    url
}

async fn send(method: &str, url: String, headers: &[(&str, &str)], body: &str) -> (u16, Value) {
    let mut request = Request::builder().method(method).uri(url);
    for (name, value) in headers {
        request = request.header(*name, *value);
    }
    let client = Client::builder(TokioExecutor::new()).build_http();
    let response = client
        .request(
            request
                .body(Full::new(Bytes::from(body.to_owned())))
                .unwrap(),
        )
        .await
        .unwrap();
    let status = response.status().as_u16();
    let bytes = response.into_body().collect().await.unwrap().to_bytes();
    (status, serde_json::from_slice(&bytes).unwrap())
}

fn token(audience: &str, expires_in: i64, kid: &str) -> String {
    let now = SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .unwrap()
        .as_secs() as i64;
    let mut header = Header::new(Algorithm::RS256);
    header.kid = Some(kid.into());
    let claims = json!({ "sub": "7", "iss": "issuer", "aud": audience, "exp": now + expires_in });
    let key = EncodingKey::from_rsa_der(KEY.to_pkcs1_der().unwrap().as_bytes());
    format!("Bearer {}", encode(&header, &claims, &key).unwrap())
}

#[tokio::test]
async fn public_route_is_forwarded_with_body_and_without_spoofed_member_id() {
    let url = gateway(upstream().await, 10).await;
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
    let url = gateway(upstream().await, 10).await;
    let authorization = token("audience", 600, "test");
    let headers = [
        ("authorization", authorization.as_str()),
        ("x-member-id", "1"),
        ("connection", "x-member-id"),
    ];
    let (status, body) = send("GET", format!("{url}/members/me"), &headers, "").await;
    assert_eq!(status, 200);
    assert_eq!(body["memberId"], "7");
    assert_eq!(body["authorization"], Value::Null);

    let (status, body) = send("GET", format!("{url}/unknown"), &headers, "").await;
    assert_eq!((status, &body["code"]), (404, &json!("NOT_FOUND")));
}

#[tokio::test]
async fn missing_or_invalid_token_is_rejected() {
    let url = gateway(upstream().await, 10).await;
    let invalid = [
        token("other", 600, "test"),
        token("audience", -600, "test"),
        token("audience", 600, "unknown"),
    ];
    for authorization in invalid
        .iter()
        .map(String::as_str)
        .chain(["", "Bearer garbage"])
    {
        let (status, body) = send(
            "GET",
            format!("{url}/members/me"),
            &[("authorization", authorization)],
            "",
        )
        .await;
        assert_eq!(
            (status, &body["code"]),
            (401, &json!("UNAUTHORIZED")),
            "{authorization}"
        );
    }
}

#[tokio::test]
async fn refresh_is_public_only_for_post() {
    let url = gateway(upstream().await, 10).await;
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
    let url = gateway(upstream().await, 100).await;
    for (method, path, expected) in [
        ("POST", "/auth/refresh", 200),
        ("POST", "/auth/refresh?x=1", 200),
        ("GET", "/members/open", 200),
        ("POST", "/members/open", 401),
        ("GET", "/auth/login", 401),
        ("POST", "/auth/login/", 401),
        ("POST", "/AUTH/LOGIN", 401),
        ("POST", "/auth/login/x", 401),
        ("GET", "/unknown", 401),
        ("POST", "/auth/%6Cogin", 404),
    ] {
        let (status, _) = send(method, format!("{url}{path}"), &[], "").await;
        assert_eq!(status, expected, "{method} {path}");
    }
}

#[tokio::test]
async fn public_route_ignores_invalid_authorization() {
    let url = gateway(upstream().await, 10).await;
    let valid = token("audience", 600, "test");
    let expired = token("audience", -600, "test");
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
async fn only_public_routes_share_rate_limit() {
    let url = gateway(upstream().await, 1).await;
    let authorization = token("audience", 600, "test");
    for _ in 0..3 {
        let (status, _) = send(
            "GET",
            format!("{url}/members/me"),
            &[("authorization", &authorization)],
            "",
        )
        .await;
        assert_eq!(status, 200);
    }
    assert_eq!(
        send("GET", format!("{url}/members/open"), &[], "").await.0,
        200
    );
    let (status, body) = send("POST", format!("{url}/auth/refresh"), &[], "").await;
    assert_eq!((status, &body["code"]), (429, &json!("TOO_MANY_REQUESTS")));
}

#[tokio::test]
async fn public_routes_are_rate_limited_per_client() {
    let url = gateway(upstream().await, 2).await;
    for path in ["/auth/login", "/auth/refresh"] {
        assert_eq!(send("POST", format!("{url}{path}"), &[], "").await.0, 200);
    }
    let (status, body) = send(
        "POST",
        format!("{url}/members"),
        &[("x-forwarded-for", "10.0.0.9")],
        "",
    )
    .await;
    assert_eq!((status, &body["code"]), (429, &json!("TOO_MANY_REQUESTS")));
}

#[tokio::test]
async fn unreachable_upstream_is_bad_gateway() {
    let url = gateway("http://127.0.0.1:1".into(), 10).await;
    let (status, body) = send("POST", format!("{url}/members"), &[], "").await;
    assert_eq!((status, &body["code"]), (502, &json!("BAD_GATEWAY")));
    let authorization = token("audience", 600, "test");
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
    let url = gateway(upstream().await, 10).await;
    let authorization = token("audience", 600, "test");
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
    let url = gateway(upstream().await, 10).await;
    let authorization = token("audience", 600, "test");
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
    let url = gateway(upstream().await, 10).await;
    let authorization = token("audience", 600, "test");
    let headers = [
        ("authorization", authorization.as_str()),
        ("authorization", authorization.as_str()),
    ];
    let (status, body) = send("GET", format!("{url}/members/me"), &headers, "").await;
    assert_eq!((status, &body["code"]), (401, &json!("UNAUTHORIZED")));

    let (status, body) = send("POST", format!("{url}/auth/refresh"), &headers, "").await;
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
    let url = gateway(upstream, 10).await;
    let started = Instant::now();
    let (status, body) = tokio::time::timeout(
        Duration::from_secs(20),
        send("POST", format!("{url}/members"), &[], ""),
    )
    .await
    .unwrap();
    assert_eq!((status, &body["code"]), (504, &json!("GATEWAY_TIMEOUT")));
    assert!(started.elapsed() >= Duration::from_secs(10));
}
