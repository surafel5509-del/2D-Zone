package com.twodzone.engine.script

import com.twodzone.engine.assertClose
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Interpreter tests for ZScript, driven through a fake [ScriptHost].
 */
class ZScriptTest {

    /** Records host interactions without any engine dependency. */
    private class FakeHost : ScriptHost {
        override var x = 0f
        override var y = 0f
        override var vx = 0f
        override var vy = 0f
        override var gravityScale = 1f
        override var onFloor = true
        override var onWall = false
        override var onCeiling = false
        override var facingRight = true
        override var time = 0f

        val anims = ArrayList<String>()
        val sounds = ArrayList<String>()
        val prints = ArrayList<String>()
        var destroyed = false
        var playerAt = Float.NaN
        var keyLeft = false

        override fun setFacing(right: Boolean) {
            facingRight = right
        }

        override fun playAnim(name: String) {
            anims.add(name)
        }

        override fun playSound(name: String) {
            sounds.add(name)
        }

        override fun floorAhead(): Boolean = onFloor

        override fun inputPressed(action: String): Boolean =
            action == "left" && keyLeft

        override fun playerX(): Float = playerAt
        override fun playerY(): Float = 0f

        override fun destroy() {
            destroyed = true
        }

        override fun print(message: String) {
            prints.add(message)
        }
    }

    private fun run(source: String): Pair<ScriptRuntime, FakeHost> {
        val host = FakeHost()
        val rt = ScriptRuntime(ScriptParser.parse(source), host)
        rt.start()
        return rt to host
    }

    @Test
    fun variablesAndArithmetic() {
        val (rt, host) = run(
            """
            var speed 60
            on ready
              set speed speed * 2 + 5
              speed speed
            end
            """.trimIndent()
        )
        assertClose(125f, host.vx)              // 60*2+5
        assertClose(125f, rt.lookup("speed"))
    }

    @Test
    fun operatorPrecedence() {
        val (rt, _) = run(
            """
            on ready
              set v 2 + 3 * 4
            end
            """.trimIndent()
        )
        assertClose(14f, rt.lookup("v"))
    }

    @Test
    fun updateRunsEveryFrame() {
        val (rt, host) = run(
            """
            on update
              add x 10
              speed 1
            end
            """.trimIndent()
        )
        rt.update(0.016f)
        rt.update(0.016f)
        assertClose(20f, rt.lookup("x"))
        assertClose(1f, host.vx)
    }

    @Test
    fun flipOnWall() {
        val (rt, host) = run(
            """
            on update
              if wall then flip
            end
            """.trimIndent()
        )
        host.onWall = true
        rt.update(0.016f)
        assertFalse(host.facingRight)
        host.onWall = false
        rt.update(0.016f)
        assertFalse(host.facingRight)      // no flip back without a wall
    }

    @Test
    fun comparisonsInConditions() {
        val (rt, host) = run(
            """
            var t 0
            on update
              add t 5
              if t > 10 then sound ding
            end
            """.trimIndent()
        )
        rt.update(1f)   // t=5, no sound
        rt.update(1f)   // t=10, 10>10 false
        assertTrue(host.sounds.isEmpty())
        rt.update(1f)   // t=15
        assertEquals(listOf("ding"), host.sounds)
    }

    @Test
    fun waitSleepsTheHandler() {
        val (rt, host) = run(
            """
            on update
              sound tick
              wait 0.5
              sound tock
            end
            """.trimIndent()
        )
        rt.update(0.1f)
        assertEquals(listOf("tick"), host.sounds)     // tock deferred
        rt.update(0.45f)                              // still sleeping
        assertEquals(listOf("tick"), host.sounds)
        rt.update(0.1f)                               // sleep elapsed -> resume remaining
        assertEquals(listOf("tick", "tock"), host.sounds)
    }

    @Test
    fun timersFirePeriodically() {
        val (rt, host) = run(
            """
            on timer 1
              sound ping
            end
            """.trimIndent()
        )
        rt.update(0.9f)
        assertTrue(host.sounds.isEmpty())
        rt.update(0.2f)
        assertEquals(1, host.sounds.size)
        rt.update(1.0f)
        assertEquals(2, host.sounds.size)
    }

    @Test
    fun hitEventIsOneShot() {
        val (rt, host) = run(
            """
            on hit
              sound ouch
              free
            end
            """.trimIndent()
        )
        rt.runEvent("hit")
        assertEquals(listOf("ouch"), host.sounds)
        assertTrue(host.destroyed)
    }

    @Test
    fun playerNearAndFacing() {
        val (rt, host) = run(
            """
            on update
              if player_near 50 then sound seen
              if facing_right then sound right
            end
            """.trimIndent()
        )
        host.playerAt = 30f
        rt.update(0.1f)
        assertEquals(listOf("seen", "right"), host.sounds)
    }

    @Test
    fun movesAndJumpsThroughHost() {
        val (rt, host) = run(
            """
            on update
              vel 40 -120
              jump 300
              gravity 0.5
            end
            """.trimIndent()
        )
        host.onFloor = true
        rt.update(0.1f)
        assertClose(40f, host.vx)
        assertClose(-300f, host.vy)       // jump overwrote -120
        assertClose(0.5f, host.gravityScale)
    }

    @Test
    fun negativeNumbersParse() {
        val (rt, _) = run(
            """
            on ready
              set dir -1
              set v 0 - 5
            end
            """.trimIndent()
        )
        assertClose(-1f, rt.lookup("dir"))
        assertClose(-5f, rt.lookup("v"))
    }

    @Test
    fun parseErrorsCarryLineNumbers() {
        val e = org.junit.Assert.assertThrows(ScriptParser.Error::class.java) {
            ScriptParser.parse("on ready\n  dance\nend")
        }
        assertTrue(e.message!!.contains("line 2"))
    }

    @Test
    fun missingEndThrows() {
        org.junit.Assert.assertThrows(ScriptParser.Error::class.java) {
            ScriptParser.parse("on ready\n  flip")
        }
    }
}
