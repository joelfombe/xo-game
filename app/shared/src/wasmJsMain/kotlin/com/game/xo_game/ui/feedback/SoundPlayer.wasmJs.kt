package com.game.xo_game.ui.feedback

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.game.xo_game.feedback.Sound
import xo_game.app.shared.generated.resources.Res

@Composable
internal actual fun rememberPlatformSoundPlayer(): SoundPlayer = remember { WebAudioSoundPlayer() }

private class WebAudioSoundPlayer : SoundPlayer {
    private val audio: JsAny? = createAudio()

    init {
        val audio = audio
        if (audio != null) Sound.entries.forEach { loadSound(audio, it.name, Res.getUri(it.path)) }
    }

    override fun play(sound: Sound) {
        val audio = audio ?: return
        playSound(audio, sound.name)
    }
}

private fun createAudio(): JsAny? = js(
    """{
        const Context = window.AudioContext || window.webkitAudioContext;
        return Context ? { context: new Context(), buffers: new Map() } : null;
    }""",
)

private fun loadSound(audio: JsAny, name: String, url: String): Unit = js(
    """{
        fetch(url)
            .then((response) => response.arrayBuffer())
            .then((bytes) => audio.context.decodeAudioData(bytes))
            .then((buffer) => audio.buffers.set(name, buffer))
            .catch(() => {});
    }""",
)

private fun playSound(audio: JsAny, name: String): Unit = js(
    """{
        const buffer = audio.buffers.get(name);
        if (!buffer) return;
        if (audio.context.state === "suspended") audio.context.resume();
        const source = audio.context.createBufferSource();
        source.buffer = buffer;
        source.connect(audio.context.destination);
        source.start();
    }""",
)
