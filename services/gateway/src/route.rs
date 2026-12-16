use crate::path_pattern::PathPattern;

#[derive(Default)]
pub struct Route {
    predicate: Vec<PathPattern>,
    pub uri: String,
}

impl Route {
    pub fn path(mut self, patterns: &[&'static str]) -> Self {
        self.predicate = patterns.iter().copied().map(PathPattern::new).collect();
        self
    }

    pub fn uri(mut self, uri: &str) -> Self {
        self.uri = uri.to_owned();
        self
    }

    pub fn matches(&self, path: &str) -> bool {
        self.predicate.iter().any(|pattern| pattern.matches(path))
    }
}
