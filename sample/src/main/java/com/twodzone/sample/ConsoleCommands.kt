package com.twodzone.sample

import com.twodzone.engine.core.Locale
import com.twodzone.engine.tools.Screenshot
import com.twodzone.sample.entities.Chaser
import com.twodzone.sample.entities.Coin
import com.twodzone.sample.entities.Enemy
import com.twodzone.sample.entities.PhysicsCrate
import com.twodzone.sample.scenes.LevelScene

/**
 * Registers the sample game's developer-console commands (toggle the console
 * with the grave key ` or the debug overlay's console button).
 */
object ConsoleCommands {

    fun install(game: PlatformerGame) {
        val console = game.console

        console.quickCommands.addAll(
            listOf(
                "help", "god", "heal", "debug",
                "spawn coin", "spawn enemy", "spawn chaser", "spawn crate",
                "speed 2", "timescale 1", "zoom 1.5", "gravity 500",
                "tp 100 200", "fps", "shot", "lang am", "clear"
            )
        )

        console.register("help", "List commands") {
            console.commands.values.joinToString("  ") { it.name }
        }

        console.register("clear", "Clear console output") {
            console.clear()
            null
        }

        console.register("god", "Toggle invulnerability") {
            val player = levelPlayer(game) ?: return@register "not in a level"
            player.godMode = !player.godMode
            "god=${player.godMode}"
        }

        console.register("heal", "Restore full health") {
            val level = levelScene(game) ?: return@register "not in a level"
            level.player.health.reset()
            level.onPlayerHurt(level.player.health.current)
            "healed"
        }

        console.register("kill", "Kill the player") {
            val player = levelPlayer(game) ?: return@register "not in a level"
            player.kill()
            "killed"
        }

        console.register("debug", "Toggle debug overlay") {
            val level = levelScene(game) ?: return@register "not in a level"
            level.toggleDebug()
            "debug=${game.config.debugPhysics}"
        }

        console.register("tp", "tp <x> <y> — teleport") { args ->
            val level = levelScene(game) ?: return@register "not in a level"
            if (args.size < 2) return@register "usage: tp x y"
            val x = args[0].toFloatOrNull() ?: return@register "bad x"
            val y = args[1].toFloatOrNull() ?: return@register "bad y"
            level.player.setPosition(x, y)
            level.camera?.snapTo(x, y)
            "teleported to $x,$y"
        }

        console.register("speed", "speed <scale> — player speed") { args ->
            val player = levelPlayer(game) ?: return@register "not in a level"
            player.speedScale = args.getOrNull(0)?.toFloatOrNull() ?: 1f
            "speedScale=${player.speedScale}"
        }

        console.register("timescale", "timescale <f> — slow motion") { args ->
            game.timeScale = args.getOrNull(0)?.toFloatOrNull() ?: 1f
            "timeScale=${game.timeScale}"
        }

        console.register("zoom", "zoom <f> — camera zoom") { args ->
            val level = levelScene(game) ?: return@register "not in a level"
            val zoom = args.getOrNull(0)?.toFloatOrNull() ?: 1f
            level.camera?.zoom = zoom
            "zoom=$zoom"
        }

        console.register("gravity", "gravity <px/s2>") { args ->
            val level = levelScene(game) ?: return@register "not in a level"
            val g = args.getOrNull(0)?.toFloatOrNull() ?: 980f
            level.physics.gravityY = g
            "gravityY=$g"
        }

        console.register("spawn", "spawn coin|enemy|chaser|crate") { args ->
            val level = levelScene(game) ?: return@register "not in a level"
            val px = level.player.position.x + 48f
            val py = level.player.position.y - 20f
            when (args.getOrNull(0)) {
                "coin" -> level.addChild(Coin(level, px, py))
                "enemy" -> {
                    val e = Enemy(level, px, py)
                    level.enemies.add(e)
                    level.addChild(e)
                }
                "chaser" -> {
                    val e = Chaser(level, px, py)
                    level.enemies.add(e)
                    level.addChild(e)
                }
                "crate" -> {
                    val c = PhysicsCrate(px, py)
                    level.crates.add(c)
                    level.addChild(c)
                }
                else -> return@register "usage: spawn coin|enemy|chaser|crate"
            }
            "spawned ${args[0]}"
        }

        console.register("fps", "Frame statistics") {
            "fps=${game.stats.fps.toInt()}  upd=${"%.1f".format(game.stats.updateMs)}ms  " +
                "rnd=${"%.1f".format(game.stats.renderMs)}ms  draws=${game.renderer.drawCalls}  " +
                "backend=${game.renderer.backendName}"
        }

        console.register("shot", "Save a screenshot (API 26+)") {
            Screenshot.capture(game.view) { file ->
                console.log(
                    if (file != null) "saved ${file.name}" else "screenshot failed (needs API 26+)"
                )
            }
            "capturing..."
        }

        console.register("lang", "lang en|am — switch language") { args ->
            Locale.language = args.getOrNull(0) ?: "en"
            game.saves.putString("lang", Locale.language)
            "lang=${Locale.language}"
        }
    }

    private fun levelScene(game: PlatformerGame): LevelScene? =
        game.sceneManager.currentScene as? LevelScene

    private fun levelPlayer(game: PlatformerGame) = levelScene(game)?.player
}
