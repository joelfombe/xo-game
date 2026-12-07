package com.game.xo_game.ui.feedback

import kotlin.js.Promise

private fun notificationsAvailable(): Boolean = js("typeof Notification !== 'undefined'")

private fun notificationPermission(): String = js("Notification.permission")

private fun requestNotificationPermission(): Promise<JsString> = js("Notification.requestPermission()")

private fun pageHidden(): Boolean = js("document.hidden")

private fun showNotification(title: String, body: String): Unit =
    js("{ try { new Notification(title, { body: body, icon: 'favicon.svg' }); } catch (e) {} }")

internal actual val platformNotifier: Notifier = object : Notifier {
    override val supported: Boolean = notificationsAvailable()

    override fun requestPermission(onResult: (Boolean) -> Unit) {
        if (!supported) return onResult(false)
        if (notificationPermission() == "granted") return onResult(true)
        requestNotificationPermission().then { result ->
            onResult(result.toString() == "granted")
            null
        }
    }

    override fun notifyInBackground(title: String, body: String) {
        if (supported && pageHidden() && notificationPermission() == "granted") showNotification(title, body)
    }
}
