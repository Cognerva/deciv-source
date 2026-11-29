import StoreKit
import UIKit

/// Asks iOS for the App Store rating prompt. The Kotlin core decides when (`ReviewPrompt`);
/// iOS decides whether the prompt actually shows (at most three times a year).
@objc(DCVReview)
public final class DCVReview: NSObject {
    @objc(request)
    public static func request() {
        let scenes = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }
        guard let scene = scenes.first(where: { $0.activationState == .foregroundActive }) ?? scenes.first else { return }
        SKStoreReviewController.requestReview(in: scene)
    }
}
