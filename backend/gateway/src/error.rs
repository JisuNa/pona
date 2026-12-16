use http_body_util::{BodyExt, Full, combinators::BoxBody};
use hyper::{Response, StatusCode, body::Bytes, header};

pub fn error(
    status: StatusCode,
    code: &str,
    message: &str,
) -> Response<BoxBody<Bytes, hyper::Error>> {
    let body = serde_json::json!({ "code": code, "message": message, "status": status.as_u16() });
    let mut response = Response::new(
        Full::new(Bytes::from(body.to_string()))
            .map_err(|never| match never {})
            .boxed(),
    );
    *response.status_mut() = status;
    response.headers_mut().insert(
        header::CONTENT_TYPE,
        header::HeaderValue::from_static("application/json"),
    );
    response
}
