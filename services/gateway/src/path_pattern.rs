pub struct PathPattern(&'static str);

impl PathPattern {
    pub fn new(pattern: &'static str) -> Self {
        Self(pattern)
    }

    pub fn matches(&self, path: &str) -> bool {
        match self.0.strip_suffix("/**") {
            Some(base) => path
                .strip_prefix(base)
                .is_some_and(|rest| rest.is_empty() || rest.starts_with('/')),
            None => path == self.0,
        }
    }
}

#[cfg(test)]
mod tests {
    use super::PathPattern;

    #[test]
    fn matches_like_spring_path_pattern() {
        let rest = PathPattern::new("/auth/**");
        for path in ["/auth", "/auth/", "/auth/login", "/auth/x/y"] {
            assert!(rest.matches(path), "{path}");
        }
        for path in ["/authx", "/AUTH/login", "/"] {
            assert!(!rest.matches(path), "{path}");
        }
        let literal = PathPattern::new("/auth/login");
        assert!(literal.matches("/auth/login"));
        for path in ["/auth/login/", "/AUTH/LOGIN", "/auth/login/x"] {
            assert!(!literal.matches(path), "{path}");
        }
    }
}
