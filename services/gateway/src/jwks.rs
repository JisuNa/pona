use http_body_util::{BodyExt, Empty, Limited};
use hyper::{Uri, body::Bytes};
use hyper_util::{
    client::legacy::{Client, connect::HttpConnector},
    rt::TokioExecutor,
};
use jsonwebtoken::{DecodingKey, jwk::JwkSet};
use std::{
    collections::HashMap,
    sync::RwLock,
    time::{Duration, Instant},
};
use tokio::sync::Mutex;

const REFETCH_INTERVAL: Duration = Duration::from_secs(10);

pub struct Jwks {
    uri: Uri,
    client: Client<HttpConnector, Empty<Bytes>>,
    keys: RwLock<HashMap<String, DecodingKey>>,
    last_fetch: Mutex<Option<(Instant, bool)>>,
}

impl Jwks {
    pub fn new(uri: Uri) -> Self {
        Self {
            uri,
            client: Client::builder(TokioExecutor::new()).build_http(),
            keys: RwLock::default(),
            last_fetch: Mutex::default(),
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
            Some((at, succeeded)) if at.elapsed() < REFETCH_INTERVAL => {
                return if succeeded { Ok(None) } else { Err(()) };
            }
            _ => {}
        }
        let fetched = tokio::time::timeout(Duration::from_secs(3), self.fetch())
            .await
            .ok()
            .flatten();
        *last_fetch = Some((Instant::now(), fetched.is_some()));
        *self.keys.write().unwrap() = fetched.ok_or(())?;
        Ok(self.cached(kid))
    }

    fn cached(&self, kid: &str) -> Option<DecodingKey> {
        self.keys.read().unwrap().get(kid).cloned()
    }

    async fn fetch(&self) -> Option<HashMap<String, DecodingKey>> {
        let response = self.client.get(self.uri.clone()).await.ok()?;
        if !response.status().is_success() {
            return None;
        }
        let body = Limited::new(response.into_body(), 64 * 1024)
            .collect()
            .await
            .ok()?
            .to_bytes();
        let set: JwkSet = serde_json::from_slice(&body).ok()?;
        Some(
            set.keys
                .iter()
                .filter_map(|jwk| {
                    Some((jwk.common.key_id.clone()?, DecodingKey::from_jwk(jwk).ok()?))
                })
                .collect(),
        )
    }
}
