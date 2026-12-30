import SwiftUI

@main
struct PonaApp: App {
    // ponytail: 토큰은 메모리에만 보관, 자동 로그인이 필요해지면 Keychain 저장 추가
    @State private var tokens: Tokens?

    var body: some Scene {
        WindowGroup {
            Group {
                if tokens != nil {
                    VStack(spacing: 16) {
                        Text("pona").font(.largeTitle.bold())
                        Button("로그아웃") { tokens = nil }
                    }
                } else {
                    LoginView { tokens = $0 }
                }
            }
            .preferredColorScheme(.light)
            .tint(.black)
        }
    }
}
