package com.game.xo_game.ui.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.game.xo_game.feedback.Sound
import xo_game.app.shared.generated.resources.Res

@Composable
internal actual fun rememberPlatformSoundPlayer(): SoundPlayer {
    val context = LocalContext.current.applicationContext
    val player = remember(context) { PoolSoundPlayer(context) }
    DisposableEffect(player) { onDispose { player.release() } }
    return player
}

private class PoolSoundPlayer(context: Context) : SoundPlayer {
    private val pool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private val ids: Map<Sound, Int> = Sound.entries.mapNotNull { sound ->
        runCatching {
            val asset = Res.getUri(sound.path).removePrefix(ASSET_PREFIX)
            context.assets.openFd(asset).use { sound to pool.load(it, 1) }
        }.getOrNull()
    }.toMap()

    override fun play(sound: Sound) {
        val id = ids[sound] ?: return
        pool.play(id, 1f, 1f, 1, 0, 1f)
    }

    fun release() = pool.release()

    private companion object {
        const val ASSET_PREFIX = "file:///android_asset/"
    }
}
