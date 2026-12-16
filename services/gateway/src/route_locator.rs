use crate::route::Route;
use hyper::Method;

#[derive(Default)]
pub struct RouteLocator {
    routes: Vec<Route>,
}

impl RouteLocator {
    pub fn route(mut self, route: impl FnOnce(Route) -> Route) -> Self {
        self.routes.push(route(Route::default()));
        self
    }

    pub fn lookup_route(&self, method: &Method, path: &str) -> Option<&Route> {
        self.routes.iter().find(|route| route.matches(method, path))
    }
}
