import SwiftUI

struct SignUpView: View {
    let onLogin: (Tokens) -> Void

    @Environment(\.dismiss) private var dismiss

    @State private var name = ""
    @State private var email = ""
    @State private var password = ""
    @State private var passwordConfirm = ""
    @State private var error: String?
    @State private var loading = false

    var body: some View {
        ScrollView {
            VStack(spacing: 12) {
                AuthHeader(title: "회원가입", subtitle: "가입 후 바로 로그인됩니다")
                TextField("이름", text: $name)
                    .textContentType(.name)
                    .ponaField()
                TextField("이메일", text: $email)
                    .textContentType(.emailAddress)
                    .keyboardType(.emailAddress)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
                    .ponaField()
                SecureField("비밀번호 (8자 이상)", text: $password)
                    .textContentType(.newPassword)
                    .ponaField()
                SecureField("비밀번호 확인", text: $passwordConfirm)
                    .textContentType(.newPassword)
                    .ponaField()
                ErrorText(message: error)
                SubmitButton(title: "가입하기", loading: loading) { Task { await signUp() } }
                    .disabled(name.isEmpty || email.isEmpty || password.isEmpty || passwordConfirm.isEmpty || loading)
                    .padding(.top, 8)
            }
            .padding(24)
        }
    }

    private func signUp() async {
        guard !loading else { return }
        guard password == passwordConfirm else {
            error = "비밀번호가 일치하지 않습니다"
            return
        }
        let email = email, password = password, name = name
        loading = true
        defer { loading = false }
        do {
            error = nil
            try await AuthAPI.signUp(email: email, password: password, name: name)
        } catch {
            self.error = error.localizedDescription
            return
        }
        do {
            onLogin(try await AuthAPI.login(email: email, password: password))
        } catch {
            dismiss()
        }
    }
}

#Preview { NavigationStack { SignUpView { _ in } } }
