pub struct Config {
    pub addr: String,
    pub member_service_url: String,
    pub product_service_url: String,
    pub order_service_url: String,
    pub jwt_issuer: String,
    pub jwt_audience: String,
    pub jwt_public_key: String,
}

impl Config {
    pub fn from_env() -> Self {
        Self {
            addr: required("GATEWAY_ADDR"),
            member_service_url: required("MEMBER_SERVICE_URL")
                .trim_end_matches('/')
                .to_owned(),
            product_service_url: required("PRODUCT_SERVICE_URL")
                .trim_end_matches('/')
                .to_owned(),
            order_service_url: required("ORDER_SERVICE_URL")
                .trim_end_matches('/')
                .to_owned(),
            jwt_issuer: required("JWT_ISSUER"),
            jwt_audience: required("JWT_AUDIENCE"),
            jwt_public_key: required("JWT_PUBLIC_KEY"),
        }
    }
}

fn required(name: &str) -> String {
    std::env::var(name)
        .ok()
        .filter(|value| !value.trim().is_empty())
        .unwrap_or_else(|| panic!("{name} 가 비어 있습니다 (.env.example 참고)"))
}
