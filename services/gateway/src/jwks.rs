use http_body_util::{BodyExt, Empty, Limited};
use hyper::{Uri, body::Bytes};
use hyper_util::{
    client::legacy::{Client, connect::HttpConnector},
    rt::TokioExecutor,
};
use jsonwebtoken::{DecodingKey, jwk::JwkSet};
use std::{
    collections::HashMap,
    error::Error,
    sync::RwLock,
    time::{Duration, Instant},
};
use tokio::sync::Mutex;
use tracing::warn;

const REFETCH_INTERVAL: Duration = Duration::from_secs(10);
const TTL: Duration = Duration::from_secs(300);

pub struct Jwks {
    uri: Uri,
    client: Client<HttpConnector, Empty<Bytes>>,
    keys: RwLock<Option<(Instant, HashMap<String, DecodingKey>)>>,
    last_fetch: Mutex<Option<(Instant, bool)>>,
    ttl: Duration,
}

impl Jwks {
    pub fn new(uri: Uri) -> Self {
        Self {
            uri,
            client: Client::builder(TokioExecutor::new()).build_http(),
            keys: RwLock::default(),
            last_fetch: Mutex::default(),
            ttl: TTL,
        }
    }

    pub async fn key(&self, kid: &str) -> Result<Option<DecodingKey>, ()> {
        if let Some(key) = self.cached(kid) {
            return Ok(Some(key));
        }
        let mut last_fetch = self.last_fetch.lock().await;
        if let Some(key) = self.cached(kid) {
            return Ok(Some(key));
        }
        match *last_fetch {
            Some((at, false)) if at.elapsed() < REFETCH_INTERVAL => return Err(()),
            Some((at, true)) if at.elapsed() < REFETCH_INTERVAL.min(self.ttl) => return Ok(None),
            _ => {}
        }
        let fetched = tokio::time::timeout(Duration::from_secs(3), self.fetch())
            .await
            .unwrap_or_else(|elapsed| Err(elapsed.into()));
        let now = Instant::now();
        *last_fetch = Some((now, fetched.is_ok()));
        let keys = fetched.map_err(|error| warn!(error = ?error, "JWKS fetch failed"))?;
        *self.keys.write().unwrap() = Some((now, keys));
        Ok(self.cached(kid))
    }

    fn cached(&self, kid: &str) -> Option<DecodingKey> {
        self.keys
            .read()
            .unwrap()
            .as_ref()
            .filter(|(fetched_at, _)| fetched_at.elapsed() < self.ttl)
            .and_then(|(_, keys)| keys.get(kid).cloned())
    }

    async fn fetch(&self) -> Result<HashMap<String, DecodingKey>, Box<dyn Error + Send + Sync>> {
        let response = self.client.get(self.uri.clone()).await?;
        if !response.status().is_success() {
            return Err(format!("unexpected status {}", response.status()).into());
        }
        let body = Limited::new(response.into_body(), 64 * 1024)
            .collect()
            .await?
            .to_bytes();
        let set: JwkSet = serde_json::from_slice(&body)?;
        Ok(set
            .keys
            .iter()
            .filter_map(|jwk| Some((jwk.common.key_id.clone()?, DecodingKey::from_jwk(jwk).ok()?)))
            .collect())
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use http_body_util::Full;
    use hyper::{Response, server::conn::http1, service::service_fn};
    use hyper_util::rt::TokioIo;
    use std::{
        convert::Infallible,
        sync::{Arc, Mutex as StdMutex},
    };
    use tokio::net::TcpListener;

    async fn upstream(kid: Arc<StdMutex<&'static str>>) -> Uri {
        let listener = TcpListener::bind("127.0.0.1:0").await.unwrap();
        let uri = format!("http://{}/", listener.local_addr().unwrap());
        tokio::spawn(async move {
            loop {
                let (stream, _) = listener.accept().await.unwrap();
                let kid = kid.clone();
                tokio::spawn(http1::Builder::new().serve_connection(
                    TokioIo::new(stream),
                    service_fn(move |_| {
                        let kid = *kid.lock().unwrap();
                        let body = serde_json::json!({ "keys": [{ "kty": "oct", "kid": kid, "k": "c2VjcmV0" }] });
                        let mut response = Response::new(Full::new(Bytes::from(body.to_string())));
                        if kid == "down" {
                            *response.status_mut() = hyper::StatusCode::INTERNAL_SERVER_ERROR;
                        }
                        async move { Ok::<_, Infallible>(response) }
                    }),
                ));
            }
        });
        uri.parse().unwrap()
    }

    #[tokio::test]
    async fn rotated_key_replaces_cached_key_after_ttl() {
        let kid = Arc::new(StdMutex::new("a"));
        let mut jwks = Jwks::new(upstream(kid.clone()).await);
        jwks.ttl = Duration::from_millis(100);
        assert!(jwks.key("a").await.unwrap().is_some());
        *kid.lock().unwrap() = "b";
        tokio::time::sleep(Duration::from_millis(150)).await;
        assert!(jwks.key("a").await.unwrap().is_none());
        assert!(jwks.key("b").await.unwrap().is_some());
        *kid.lock().unwrap() = "down";
        tokio::time::sleep(Duration::from_millis(150)).await;
        assert!(jwks.key("b").await.is_err());
    }
}
