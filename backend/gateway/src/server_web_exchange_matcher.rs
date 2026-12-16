use crate::route::path_matches;
use hyper::Method;

pub enum ServerWebExchangeMatcher {
    PathMatchers(Method, Vec<&'static str>),
    AnyExchange,
}

impl ServerWebExchangeMatcher {
    pub fn matches(&self, method: &Method, path: &str) -> bool {
        match self {
            Self::PathMatchers(expected, paths) => {
                method == expected && paths.iter().any(|pattern| path_matches(pattern, path))
            }
            Self::AnyExchange => true,
        }
    }
}
