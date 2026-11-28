package com.twodzone.engine.graphics

/**
 * Name-keyed texture regions, used by [core.SerializableNode] implementations
 * so scenes can round-trip through [core.SceneIO] without serializing pixels.
 *
 * ```
 * AssetRegistry.register("tiles.grass") { TextureRegion.of(grassTexture) }
 * ```
 */
object AssetRegistry {

    private val providers = HashMap<String, () -> TextureRegion?>()

    fun register(key: String, provider: () -> TextureRegion?) {
        providers[key] = provider
    }

    fun regionFor(key: String): TextureRegion? = providers[key]?.invoke()

    fun keys(): List<String> = providers.keys.sorted()
}
