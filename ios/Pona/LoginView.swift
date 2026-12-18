import SwiftUI

struct LoginView: View {
    let onLogin: (Tokens) -> Void

    @State private var email = ""
    @State private var password = ""
    @State private var error: String?
    @State private var loading = false

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 12) {
                    AuthHeader(title: "로그인", subtitle: "이메일과 비밀번호로 로그인하세요")
                    TextField("이메일", text: $email)
                        .textContentType(.emailAddress)
                        .keyboardType(.emailAddress)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                        .ponaField()
                    SecureField("비밀번호", text: $password)
                        .textContentType(.password)
                        .ponaField()
                    ErrorText(message: error)
                    SubmitButton(title: "로그인", loading: loading) { Task { await login() } }
                        .disabled(email.isEmpty || password.isEmpty || loading)
                        .padding(.top, 8)
                    HStack(spacing: 4) {
                        Text("아직 회원이 아니신가요?").foregroundStyle(Color.ponaMuted)
                        NavigationLink("회원가입") { SignUpView(onLogin: onLogin) }
                            .fontWeight(.semibold)
                            .foregroundStyle(Color.ponaPlum)
                    }
                    .font(.subheadline)
                    .padding(.top, 16)
                }
                .padding(24)
            }
        }
    }

    private func login() async {
        guard !loading else { return }
        loading = true
        defer { loading = false }
        do {
            error = nil
            onLogin(try await AuthAPI.login(email: email, password: password))
        } catch {
            self.error = error.localizedDescription
        }
    }
}

#Preview { LoginView { _ in } }
