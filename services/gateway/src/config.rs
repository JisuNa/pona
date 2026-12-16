use std::time::Duration;

pub struct Config {
    pub addr: String,
    pub member_service_url: String,
    pub jwt_issuer: String,
    pub jwt_audience: String,
    pub public_routes: String,
    pub rate_limit: u32,
    pub rate_window: Duration,
}

impl Config {
    pub fn from_env() -> Self {
        Self {
            addr: required("GATEWAY_ADDR"),
            member_service_url: required("MEMBER_SERVICE_URL")
                .trim_end_matches('/')
                .to_owned(),
            jwt_issuer: required("JWT_ISSUER"),
            jwt_audience: required("JWT_AUDIENCE"),
            public_routes: required("PUBLIC_ROUTES"),
            rate_limit: 10,
            rate_window: Duration::from_secs(60),
        }
    }
}

fn required(name: &str) -> String {
    std::env::var(name)
        .ok()
        .filter(|value| !value.trim().is_empty())
        .unwrap_or_else(|| panic!("{name} 가 비어 있습니다 (.env.example 참고)"))
}
