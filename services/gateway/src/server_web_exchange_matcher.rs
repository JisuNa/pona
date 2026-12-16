use hyper::Method;

pub enum ServerWebExchangeMatcher {
    PathMatchers(Method, Vec<&'static str>),
    AnyExchange,
}

impl ServerWebExchangeMatcher {
    pub fn matches(&self, method: &Method, path: &str) -> bool {
        match self {
            Self::PathMatchers(expected, paths) => method == expected && paths.contains(&path),
            Self::AnyExchange => true,
        }
    }
}
