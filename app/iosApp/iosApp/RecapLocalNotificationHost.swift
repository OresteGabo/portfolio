import Shared
import UserNotifications

struct RecapLocalNotificationRoute: Equatable {
    static let identifier = "inzira.recap.year-to-date"
    private static let workspaceKey = "recapWorkspace"
    private static let yearKey = "recapYear"

    let workspaceTag: String
    let year: String

    init(workspaceTag: String, year: String) {
        self.workspaceTag = workspaceTag
        self.year = year
    }

    init?(_ request: UNNotificationRequest) {
        guard request.identifier == Self.identifier,
              !(request.trigger is UNPushNotificationTrigger),
              let workspaceTag = request.content.userInfo[Self.workspaceKey] as? String,
              let year = request.content.userInfo[Self.yearKey] as? String else { return nil }
        self.init(workspaceTag: workspaceTag, year: year)
    }

    var userInfo: [AnyHashable: Any] { [Self.workspaceKey: workspaceTag, Self.yearKey: year] }
}

@MainActor
final class RecapLocalNotificationHost {
    static let shared = RecapLocalNotificationHost()

    private let center = UNUserNotificationCenter.current()
    private var pendingRoute: RecapLocalNotificationRoute?
    private var pendingDelivery: Task<Void, Never>?

    func install() {
        LocalRecapAlertBridge.shared.install(show: { workspaceTag, year, title, body in
            self.show(.init(workspaceTag: workspaceTag, year: year), title: title, body: body)
        }, clear: {
            self.clear()
        })
    }

    private func show(_ route: RecapLocalNotificationRoute, title: String, body: String) {
        guard pendingRoute != route else { return }
        let previousDelivery = pendingDelivery
        clear()
        pendingRoute = route
        pendingDelivery = Task {
            defer {
                if !Task.isCancelled {
                    pendingRoute = nil
                    pendingDelivery = nil
                }
            }
            // A cancellation can race the system's completion of an add request. Wait for old cleanup.
            await previousDelivery?.value
            guard !Task.isCancelled else { return }
            do {
                let status = await center.notificationSettings().authorizationStatus
                guard !Task.isCancelled else { return }
                switch status {
                case .authorized, .provisional:
                    break
                case .notDetermined:
                    guard try await center.requestAuthorization(options: [.alert]) else {
                        if !Task.isCancelled { debugStatus("permission unavailable") }
                        return
                    }
                default:
                    debugStatus("permission unavailable")
                    return
                }
                guard !Task.isCancelled else { return }
                let content = UNMutableNotificationContent()
                content.title = title
                content.body = body
                content.userInfo = route.userInfo
                try await center.add(UNNotificationRequest(
                    identifier: RecapLocalNotificationRoute.identifier,
                    content: content,
                    trigger: nil
                ))
                if Task.isCancelled { removeNotification() }
                else { debugStatus("local notification scheduled") }
            } catch {
                if !Task.isCancelled { debugStatus("local notification could not be scheduled") }
            }
        }
    }

    private func clear() {
        pendingDelivery?.cancel()
        pendingRoute = nil
        removeNotification()
    }

    private func removeNotification() {
        let identifiers = [RecapLocalNotificationRoute.identifier]
        center.removePendingNotificationRequests(withIdentifiers: identifiers)
        center.removeDeliveredNotifications(withIdentifiers: identifiers)
    }

    private func debugStatus(_ message: String) {
        #if DEBUG
        print("Inzira recap \(message)")
        #endif
    }
}
