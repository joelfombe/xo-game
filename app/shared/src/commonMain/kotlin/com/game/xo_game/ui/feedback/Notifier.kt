package com.game.xo_game.ui.feedback

internal interface Notifier {
    val supported: Boolean
    fun requestPermission(onResult: (Boolean) -> Unit)
    fun notifyInBackground(title: String, body: String)
}

internal expect val platformNotifier: Notifier
