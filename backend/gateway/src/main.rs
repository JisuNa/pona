use gateway::{
    config::Config,
    gateway::{Gateway, route_locator},
};
use std::sync::Arc;
use tokio::{
    net::TcpListener,
    signal::unix::{SignalKind, signal},
};

#[tokio::main]
async fn main() {
    tracing_subscriber::fmt().init();
    let config = Config::from_env();
    let listener = TcpListener::bind(&config.addr)
        .await
        .expect("GATEWAY_ADDR 에 바인드할 수 없습니다");
    let routes = route_locator(
        &config.member_service_url,
        &config.product_service_url,
        &config.order_service_url,
    );
    Arc::new(Gateway::new(config, routes))
        .serve(listener, shutdown_signal())
        .await;
}

async fn shutdown_signal() {
    let mut terminate =
        signal(SignalKind::terminate()).expect("SIGTERM 핸들러를 등록할 수 없습니다");
    let mut interrupt =
        signal(SignalKind::interrupt()).expect("SIGINT 핸들러를 등록할 수 없습니다");
    tokio::select! {
        _ = terminate.recv() => {}
        _ = interrupt.recv() => {}
    }
    tracing::info!("shutdown signal received");
}
