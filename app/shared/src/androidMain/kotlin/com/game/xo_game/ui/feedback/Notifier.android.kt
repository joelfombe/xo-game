package com.game.xo_game.ui.feedback

internal actual val platformNotifier: Notifier = object : Notifier {
    override val supported: Boolean = false
    override fun requestPermission(onResult: (Boolean) -> Unit) = onResult(false)
    override fun notifyInBackground(title: String, body: String) = Unit
}
