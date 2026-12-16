use crate::path_pattern::PathPattern;
use hyper::Method;

pub enum ServerWebExchangeMatcher {
    PathMatchers(Method, Vec<PathPattern>),
    AnyExchange,
}

impl ServerWebExchangeMatcher {
    pub fn matches(&self, method: &Method, path: &str) -> bool {
        match self {
            Self::PathMatchers(expected, patterns) => {
                method == expected && patterns.iter().any(|pattern| pattern.matches(path))
            }
            Self::AnyExchange => true,
        }
    }
}
