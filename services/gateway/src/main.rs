use gateway::{config::Config, gateway::Gateway};
use std::sync::Arc;
use tokio::net::TcpListener;

#[tokio::main]
async fn main() {
    tracing_subscriber::fmt().init();
    let config = Config::from_env();
    let listener = TcpListener::bind(&config.addr)
        .await
        .expect("GATEWAY_ADDR 에 바인드할 수 없습니다");
    Arc::new(Gateway::new(config)).serve(listener).await;
}
