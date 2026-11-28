package com.twodzone.sample

import android.view.KeyEvent
import com.twodzone.engine.core.Game
import com.twodzone.sample.audio.GameAudio
import com.twodzone.sample.gfx.GameAssets
import com.twodzone.sample.scenes.MenuScene

/**
 * The sample game built on the 2D-Zone engine: a complete pixel platformer.
 */
class PlatformerGame : Game() {

    lateinit var gfx: GameAssets
        private set

    lateinit var sfx: GameAudio
        private set

    lateinit var saves: com.twodzone.engine.core.SaveSystem
        private set

    override fun onCreate() {
        config.virtualWidth = 480
        config.virtualHeight = 270
        config.targetFps = 60

        // Localization + persistent saves.
        I18n.install()
        saves = com.twodzone.engine.core.SaveSystem(view.context)
        com.twodzone.engine.core.Locale.language = saves.getString("lang", "en")

        // Procedural graphics + sound: no binary assets needed.
        gfx = GameAssets()
        sfx = GameAudio(view.context, audio)

        bindKeys()
        ConsoleCommands.install(this)
        sceneManager.switch(MenuScene())
    }

    private fun bindKeys() {
        // Hardware/Bluetooth keyboards and emulators.
        input.bindKey("left", KeyEvent.KEYCODE_DPAD_LEFT)
        input.bindKey("left", KeyEvent.KEYCODE_A)
        input.bindKey("right", KeyEvent.KEYCODE_DPAD_RIGHT)
        input.bindKey("right", KeyEvent.KEYCODE_D)
        input.bindKey("up", KeyEvent.KEYCODE_DPAD_UP)
        input.bindKey("up", KeyEvent.KEYCODE_W)
        input.bindKey("down", KeyEvent.KEYCODE_DPAD_DOWN)
        input.bindKey("down", KeyEvent.KEYCODE_S)
        input.bindKey("jump", KeyEvent.KEYCODE_SPACE)
        input.bindKey("jump", KeyEvent.KEYCODE_DPAD_UP)
        input.bindKey("jump", KeyEvent.KEYCODE_W)
        input.bindKey("attack", KeyEvent.KEYCODE_J)
        input.bindKey("attack", KeyEvent.KEYCODE_X)
        input.bindKey("pause", KeyEvent.KEYCODE_BACK)
        input.bindKey("pause", KeyEvent.KEYCODE_P)
        input.bindKey("debug", KeyEvent.KEYCODE_F1)
        input.bindKey("confirm", KeyEvent.KEYCODE_ENTER)
    }
}
