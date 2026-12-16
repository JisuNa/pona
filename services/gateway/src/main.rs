use gateway::{
    config::Config,
    gateway::{Gateway, route_locator},
};
use std::sync::Arc;
use tokio::net::TcpListener;

#[tokio::main]
async fn main() {
    tracing_subscriber::fmt().init();
    let config = Config::from_env();
    let listener = TcpListener::bind(&config.addr)
        .await
        .expect("GATEWAY_ADDR 에 바인드할 수 없습니다");
    let routes = route_locator(&config.member_service_url, &config.product_service_url);
    Arc::new(Gateway::new(config, routes)).serve(listener).await;
}
