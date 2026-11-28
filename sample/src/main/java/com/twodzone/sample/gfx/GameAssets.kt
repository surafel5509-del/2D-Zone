package com.twodzone.sample.gfx

import android.graphics.Color
import com.twodzone.engine.graphics.TextureRegion

/**
 * Every visual in the game, generated at startup from text char-maps and
 * procedural painting (see [PixelArt]).
 */
class GameAssets {

    // ------------------------------------------------------------------ tiles
    val grass: TextureRegion = TextureRegion.of(PixelArt.grassTile())
    val dirt: TextureRegion = TextureRegion.of(PixelArt.dirtTile())
    val stone: TextureRegion = TextureRegion.of(PixelArt.stoneTile())
    val plank: TextureRegion = TextureRegion.of(PixelArt.plankTile())
    val spike: TextureRegion = TextureRegion.of(PixelArt.spikeTile())

    // ------------------------------------------------------------------ hero
    private val heroPalette = mapOf(
        'k' to Color.rgb(26, 26, 46),
        'h' to Color.rgb(122, 72, 40),
        's' to Color.rgb(255, 199, 150),
        'e' to Color.rgb(30, 30, 50),
        'b' to Color.rgb(56, 120, 210),
        'p' to Color.rgb(52, 58, 110),
        'g' to Color.rgb(42, 92, 62),
        'r' to Color.rgb(214, 72, 64)
    )

    private fun heroFrame(head: List<String>, torso: List<String>, legs: List<String>) =
        TextureRegion.of(PixelArt.sprite(head + torso + legs, heroPalette))

    private val heroHead = listOf(
        "...hhhhh....",
        "..hhhhhhh...",
        "..hsssssh...",
        "..hssessh...",
        "...ssssk...."
    )

    private val heroHeadHurt = listOf(
        "...hhhhh....",
        "..hhhhhhh...",
        "..hsssssh...",
        "..hsseesh...",
        "...ssssk...."
    )

    private val heroTorso = listOf(
        "..kbbbbk....",
        ".kbbbbbbk...",
        ".kbbbrbbk...",
        "..kbbbbk...."
    )

    private val heroTorsoAttack1 = listOf(
        "..kbbbbk....",
        ".kbbbbbbk...",
        ".kbbbrbbk...",
        "..kbbbbrrk.."
    )

    private val heroTorsoAttack2 = listOf(
        "..kbbbbk....",
        ".kbbbbbbk...",
        ".kbbbbbrrk.",
        "..kbbbrrrrk."
    )

    private val legsStand = listOf(
        "..kppppk....",
        "..kppppk....",
        "..kpp.ppk...",
        "..kgg.ggk...",
        "..kkk.kkk..."
    )

    private val legsRunA = listOf(
        "..kppppk....",
        ".kpp..ppk...",
        ".kpp..ppk...",
        ".kgg..ggk...",
        ".kkk..kkk..."
    )

    private val legsRunB = listOf(
        "..kppppk....",
        "..kppppk....",
        "..kppppk....",
        "..kggggk....",
        "..kkkkkk...."
    )

    private val legsJump = listOf(
        "..kppppk....",
        ".kppppppk...",
        ".kggggggk...",
        ".kkkkkkkk...",
        "............"
    )

    private val legsFall = listOf(
        "..kppppk....",
        ".kpp..ppk...",
        ".kgg...ggk..",
        ".kkk...kkk..",
        "............"
    )

    val heroIdle: List<TextureRegion> = listOf(
        heroFrame(heroHead, heroTorso, legsStand),
        heroFrame(heroHead, heroTorso, legsRunB)
    )

    val heroRun: List<TextureRegion> = listOf(
        heroFrame(heroHead, heroTorso, legsRunA),
        heroFrame(heroHead, heroTorso, legsRunB),
        heroFrame(heroHead, heroTorso, legsRunA),
        heroFrame(heroHead, heroTorso, legsStand)
    )

    val heroJump: TextureRegion = heroFrame(heroHead, heroTorso, legsJump)
    val heroFall: TextureRegion = heroFrame(heroHead, heroTorso, legsFall)

    val heroAttack: List<TextureRegion> = listOf(
        heroFrame(heroHead, heroTorsoAttack1, legsStand),
        heroFrame(heroHead, heroTorsoAttack2, legsRunA)
    )

    val heroHurt: TextureRegion = heroFrame(heroHeadHurt, heroTorso, legsFall)

    // ---------------------------------------------------------------- enemy
    private val enemyPalette = mapOf(
        'k' to Color.rgb(40, 28, 56),
        'm' to Color.rgb(140, 80, 180),
        'l' to Color.rgb(178, 118, 218),
        'e' to Color.rgb(240, 240, 245),
        'f' to Color.rgb(30, 24, 40)
    )

    val enemyWalk: List<TextureRegion> = listOf(
        TextureRegion.of(
            PixelArt.sprite(
                listOf(
                    "...kkkkkk...",
                    "..kmmmmmmk..",
                    ".kmmmmmmmmk.",
                    ".kmekmmmekm.",
                    ".kmfkmmmfkm.",
                    ".kmmmmmmmmk.",
                    ".klmmmmmmlk.",
                    "..kmmmmmmk..",
                    "...kkkkkk...",
                    "............"
                ), enemyPalette
            )
        ),
        TextureRegion.of(
            PixelArt.sprite(
                listOf(
                    "...kkkkkk...",
                    "..kmmmmmmk..",
                    ".kmmmmmmmmk.",
                    ".kmekmmmekm.",
                    ".kmfkmmmfkm.",
                    ".kmmmmmmmmk.",
                    ".klmmmmmmlk.",
                    "..kmmmmmmk..",
                    ".kkkkkkkkkk.",
                    "............"
                ), enemyPalette
            )
        )
    )

    val enemyFlat: TextureRegion = TextureRegion.of(
        PixelArt.sprite(
            listOf(
                "............",
                "............",
                "............",
                "............",
                "............",
                "...kkkkkk...",
                "..kmmmmmmk..",
                ".kmmmmmmmmk.",
                ".klmmmmmmlk.",
                ".kkkkkkkkkk."
            ), enemyPalette
        )
    )

    // ----------------------------------------------------------------- coins
    val coinFrames: List<TextureRegion> = (0 until 6).map { i ->
        TextureRegion.of(PixelArt.coinFrame(i / 6f))
    }

    // ------------------------------------------------------------------- ui
    val heartFull: TextureRegion = TextureRegion.of(PixelArt.heart(full = true))
    val heartEmpty: TextureRegion = TextureRegion.of(PixelArt.heart(full = false))
    val flag: TextureRegion = TextureRegion.of(PixelArt.flag())
    val checkpoint: TextureRegion = TextureRegion.of(PixelArt.checkpoint())
    val crate: TextureRegion = TextureRegion.of(PixelArt.crate())

    // ----------------------------------------------------------- backgrounds
    val sky: TextureRegion = TextureRegion.of(PixelArt.skyGradient())
    val clouds: TextureRegion = TextureRegion.of(PixelArt.clouds())
    val hills: TextureRegion = TextureRegion.of(PixelArt.hills())
}
