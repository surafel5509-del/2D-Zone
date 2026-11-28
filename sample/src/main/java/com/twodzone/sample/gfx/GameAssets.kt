package com.twodzone.sample.gfx

import android.graphics.Color
import com.twodzone.engine.graphics.Texture
import com.twodzone.engine.graphics.TextureAtlas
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

    private fun heroTexture(head: List<String>, torso: List<String>, legs: List<String>): Texture =
        PixelArt.sprite(head + torso + legs, heroPalette)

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

    // The hero's frames packed into one atlas (TextureAtlas engine tool).
    private val heroPacked = TextureAtlas.pack(
        listOf(
            heroTexture(heroHead, heroTorso, legsStand),         // 0
            heroTexture(heroHead, heroTorso, legsRunB),          // 1
            heroTexture(heroHead, heroTorso, legsRunA),          // 2
            heroTexture(heroHead, heroTorso, legsRunB),          // 3
            heroTexture(heroHead, heroTorso, legsRunA),          // 4
            heroTexture(heroHead, heroTorso, legsStand),         // 5
            heroTexture(heroHead, heroTorso, legsJump),          // 6
            heroTexture(heroHead, heroTorso, legsFall),          // 7
            heroTexture(heroHead, heroTorsoAttack1, legsStand),  // 8
            heroTexture(heroHead, heroTorsoAttack2, legsRunA),   // 9
            heroTexture(heroHeadHurt, heroTorso, legsFall)       // 10
        )
    )

    val heroIdle: List<TextureRegion> = listOf(heroPacked.regions[0], heroPacked.regions[1])

    val heroRun: List<TextureRegion> = listOf(
        heroPacked.regions[2], heroPacked.regions[3],
        heroPacked.regions[4], heroPacked.regions[5]
    )

    val heroJump: TextureRegion = heroPacked.regions[6]
    val heroFall: TextureRegion = heroPacked.regions[7]

    val heroAttack: List<TextureRegion> = listOf(heroPacked.regions[8], heroPacked.regions[9])

    val heroHurt: TextureRegion = heroPacked.regions[10]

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
