import SwiftUI

// piyonna.com 의 CSS 토큰 기준
extension Color {
    static let ponaText = Color.black.opacity(0.81)
    static let ponaMuted = Color.black.opacity(0.53)
    static let ponaBorder = Color.black.opacity(0.13)
    static let ponaPlum = Color(red: 0x9E / 255, green: 0x4C / 255, blue: 0x88 / 255)
    static let ponaBlush = Color(red: 0xF9 / 255, green: 0xEB / 255, blue: 0xF3 / 255)
    static let ponaError = Color(red: 0x8B / 255, green: 0, blue: 0)
}

struct PrimaryButtonStyle: ButtonStyle {
    @Environment(\.isEnabled) private var isEnabled
    var loading = false

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.headline)
            .foregroundStyle(.white)
            .frame(maxWidth: .infinity, minHeight: 52)
            .background(configuration.isPressed ? Color(white: 0.2) : .black, in: .rect(cornerRadius: 14))
            .opacity(!isEnabled && !loading ? 0.3 : 1)
    }
}

extension View {
    func ponaField() -> some View {
        padding(.horizontal, 16)
            .frame(minHeight: 52)
            .overlay(RoundedRectangle(cornerRadius: 4).stroke(Color.ponaBorder))
            .foregroundStyle(Color.ponaText)
    }
}

struct AuthHeader: View {
    let title: String
    let subtitle: String

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text("pona")
                .font(.system(size: 36, weight: .bold, design: .rounded))
                .foregroundStyle(Color.ponaPlum)
                .padding(.horizontal, 14)
                .padding(.vertical, 4)
                .background(Color.ponaBlush, in: .capsule)
            Text(title).font(.title.bold()).foregroundStyle(.black).padding(.top, 24)
            Text(subtitle).font(.subheadline).foregroundStyle(Color.ponaMuted)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.bottom, 16)
    }
}

struct SubmitButton: View {
    let title: String
    let loading: Bool
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            if loading { ProgressView().tint(.white) } else { Text(title) }
        }
        .buttonStyle(PrimaryButtonStyle(loading: loading))
        .accessibilityLabel(title)
    }
}

struct ErrorText: View {
    let message: String?

    var body: some View {
        if let message {
            Text(message).font(.footnote).foregroundStyle(Color.ponaError)
        }
    }
}
