package com.twodzone.engine.core

/** How the virtual resolution maps onto the device screen. */
enum class ResizeMode {
    /** Letterboxed, uniform scale (recommended for pixel art). */
    FIT,

    /** Fills the screen (may crop the virtual view). */
    STRETCH
}

/** Which rendering backend to use. */
enum class RenderAPI {
    /** Try OpenGL (GPU, batched), fall back to Canvas automatically. */
    AUTO,

    /** Force the software Canvas renderer. */
    CANVAS,

    /** Force the OpenGL renderer (no fallback). */
    OPENGL
}

/** Engine configuration, set before the game view starts its loop. */
class EngineConfig {
    /** Virtual (game) resolution. All game logic and UI work in these units. */
    var virtualWidth: Int = 480
    var virtualHeight: Int = 270

    /** Render target FPS (frame limiter). */
    var targetFps: Int = 60

    /** Fixed simulation step in Hz (the update runs at a stable rate). */
    var fixedStepHz: Int = 60

    var resizeMode: ResizeMode = ResizeMode.FIT

    /** Rendering backend (GPU OpenGL with Canvas fallback by default). */
    var renderBackend: RenderAPI = RenderAPI.AUTO

    /** Draws the engine debug overlay (fps, draw calls, body count). */
    var debugOverlay: Boolean = false

    /** Draws collision shapes over the scene. */
    var debugPhysics: Boolean = false
}

/** Runtime frame statistics. */
class GameStats {
    /** Measured frames per second (smoothed). */
    var fps: Float = 0f

    /** Smoothed duration of one update pass, milliseconds. */
    var updateMs: Float = 0f

    /** Smoothed duration of one render pass, milliseconds. */
    var renderMs: Float = 0f

    /** Raw frame delta of the last rendered frame, milliseconds. */
    var frameMs: Float = 16.7f

    /** Total updates since startup. */
    var updateCount: Long = 0

    /** Total rendered frames since startup. */
    var frameCount: Long = 0
}
