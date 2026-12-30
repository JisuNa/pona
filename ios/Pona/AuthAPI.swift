import Foundation

struct Tokens: Decodable {
    let accessToken: String
    let tokenType: String
    let expiresIn: Int
    let refreshToken: String?
}

struct AuthError: LocalizedError {
    let errorDescription: String?
}

enum AuthAPI {
    // ponytail: 로컬 gateway 고정, 배포 환경이 생기면 빌드 설정으로 분리
    static let baseURL = URL(string: "http://localhost:8000")!

    static func signUp(email: String, password: String, name: String) async throws {
        _ = try await post("/members", ["email": email, "password": password, "name": name])
    }

    static func login(email: String, password: String) async throws -> Tokens {
        let data = try await post("/auth/login", ["email": email, "password": password])
        return try JSONDecoder().decode(DataBody<Tokens>.self, from: data).data
    }

    private struct DataBody<T: Decodable>: Decodable { let data: T }
    private struct ErrorBody: Decodable { let message: String }

    private static func post(_ path: String, _ body: [String: String]) async throws -> Data {
        var request = URLRequest(url: baseURL.appending(path: path))
        request.httpMethod = "POST"
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        request.httpBody = try JSONEncoder().encode(body)

        let data: Data
        let response: URLResponse
        do {
            (data, response) = try await URLSession.shared.data(for: request)
        } catch {
            throw AuthError(errorDescription: "서버에 연결할 수 없습니다")
        }
        guard let http = response as? HTTPURLResponse, (200..<300).contains(http.statusCode) else {
            let message = (try? JSONDecoder().decode(ErrorBody.self, from: data))?.message
            throw AuthError(errorDescription: message ?? "요청을 처리하지 못했습니다")
        }
        return data
    }
}
