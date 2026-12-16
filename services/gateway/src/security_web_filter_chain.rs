use crate::{access::Access, server_web_exchange_matcher::ServerWebExchangeMatcher};
use hyper::Method;

#[derive(Default)]
pub struct SecurityWebFilterChain {
    rules: Vec<(ServerWebExchangeMatcher, bool)>,
}

impl SecurityWebFilterChain {
    pub fn path_matchers(self, method: Method, paths: &[&'static str]) -> Access {
        Access::new(
            self,
            ServerWebExchangeMatcher::PathMatchers(method, paths.to_vec()),
        )
    }

    pub fn any_exchange(self) -> Access {
        Access::new(self, ServerWebExchangeMatcher::AnyExchange)
    }

    pub fn add(mut self, matcher: ServerWebExchangeMatcher, authenticated: bool) -> Self {
        self.rules.push((matcher, authenticated));
        self
    }

    pub fn requires_authentication(&self, method: &Method, path: &str) -> bool {
        self.rules
            .iter()
            .find(|(matcher, _)| matcher.matches(method, path))
            .is_none_or(|(_, authenticated)| *authenticated)
    }
}
