use hyper::Method;

#[derive(Default)]
pub struct Route {
    method: Method,
    paths: Vec<&'static str>,
    pub uri: String,
}

impl Route {
    pub fn method(mut self, method: Method) -> Self {
        self.method = method;
        self
    }

    pub fn path(mut self, paths: &[&'static str]) -> Self {
        self.paths = paths.to_vec();
        self
    }

    pub fn uri(mut self, uri: &str) -> Self {
        self.uri = uri.to_owned();
        self
    }

    pub fn matches(&self, method: &Method, path: &str) -> bool {
        self.method == method && self.paths.contains(&path)
    }
}
