use crate::{
    security_web_filter_chain::SecurityWebFilterChain,
    server_web_exchange_matcher::ServerWebExchangeMatcher,
};

pub struct Access {
    chain: SecurityWebFilterChain,
    matcher: ServerWebExchangeMatcher,
}

impl Access {
    pub fn new(chain: SecurityWebFilterChain, matcher: ServerWebExchangeMatcher) -> Self {
        Self { chain, matcher }
    }

    pub fn permit_all(self) -> SecurityWebFilterChain {
        self.chain.add(self.matcher, false)
    }

    pub fn authenticated(self) -> SecurityWebFilterChain {
        self.chain.add(self.matcher, true)
    }
}
