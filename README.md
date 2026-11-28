# 2D-Zone v2 — A Professional 2D Game Engine for Android, Built From Scratch in Kotlin

**2D-Zone** is a professional, full working 2D game engine for Android written in Kotlin **from scratch** —
no Unity, no Godot, no libGDX, no game-maker templates. It is a real engine (GPU renderer, game loop,
physics, scene graph, tilemaps, input, audio, particles, animation, tweening, camera, UI, debugging)
and it ships with a **complete playable pixel platformer** built entirely on top of it to prove every
system works.

Everything is generated procedurally at runtime — the pixel-art sprites, the tiles, the sound
effects and the chiptune music are all synthesized by code. **Zero binary assets.**

---

## What's new in v2

- **GPU rendering** — an OpenGL ES 2.0 backend with **automatic sprite batching** (thousands of
  sprites in a handful of draw calls), shader-based, with a text-texture cache — and automatic
  fallback to the proven Canvas renderer (`EngineConfig.renderBackend = AUTO | OPENGL | CANVAS`)
- **Frame profiler** — per-phase update/render timings, draw-call and body counters, live backend
  name in the debug overlay (toggle in-game with **F1** or the **D** button)
- **Keyframe animation** — `AnimationClip` / `AnimationPlayer` with eased keyframe tracks driving
  any property
- **StateMachine** — clean FSM for player states, AI, menus
- **JSON scene serialization** — `SceneIO` saves/loads node trees (levels, UI, prefabs) with a
  pluggable type registry and per-node custom properties
- **Physics broadphase** — spatial-hash grid turning pair tests from O(n²) to near O(n)
- **Dynamic body pushing** — kinematic bodies now shove rigid bodies; the new **physics crates** in
  the sample can be pushed around and launched with attacks
- **Object pool** — `Pool<T>` utility for allocation-free spawning
- **Positional audio** — distance-attenuated, stereo-panned `playAt(name, x, y, camera)`
- **Profiler stats** — smoothed `updateMs` / `renderMs` in `GameStats`

---

## Feature Overview

### Engine (`:engine`)

| System | What you get |
|---|---|
| **Rendering** | OpenGL ES 2.0 batched backend + Canvas fallback, virtual resolution (480×270, letterboxed), camera transform, z-index ordering, screen-space (HUD) pass, texture regions, tint/flip/rotate |
| **Game loop** | Dedicated render thread, fixed-timestep simulation with accumulator, frame limiter, per-phase timing stats |
| **Scene graph** | Godot-style `Node` / `Node2D` tree with transforms, lifecycle (`onReady`, `process`, `onRemoved`), `queueFree`, scene stack with pause overlays, JSON save/load (`SceneIO`) |
| **Physics** | Custom 2D solver: `moveAndSlide` (one-way platforms, mover carrying, floor snap, rigid pushing), impulse resolution with friction & restitution, spatial-hash broadphase, `Area2D` sensors with signals, raycasts, layer masks |
| **Animation** | Keyframe `AnimationClip`/`AnimationPlayer` with easings, `StateMachine` FSM |
| **Tilemaps** | `TileSet` + `TileMap` with solid / one-way / hazard tiles, viewport culling, physics queries |
| **Camera** | Target following with smoothing, world limits, screen shake |
| **Input** | Action map, key bindings, thread-safe UI→game-thread event queue, engine-rendered virtual joystick + buttons |
| **Audio** | SoundPool SFX + MediaPlayer music, `WavSynth` procedural synthesis, positional playback with pan |
| **Particles** | Pooled emitter with size/color/lifetime curves, gravity, spin |
| **Tweening** | Easing library (quad/cubic/back/elastic/bounce/…), tween manager, delayed calls |
| **UI** | Screen-space `UIButton`, `UIPanel`, `TextLabel` |
| **Parallax** | Infinite tiling parallax layers with per-axis scroll factors |
| **Debug** | Profiler overlay (fps, ms, draws, bodies), collision-shape rendering |
| **Utilities** | Object pool, spatial hash, 2D matrix math, signals |

### Sample game (`:sample`)

A full platformer — the proof that the engine is real:

- Run, jump (variable height, coyote time, jump buffering), melee attack
- Enemy blobs with patrol + chase AI, stompable, edge detection via raycasts
- **Physics crates** — push them by walking into them, launch them with attacks
- Coins, hearts/health, knockback + invulnerability frames, death & checkpoint respawn
- Moving platforms (horizontal + vertical) that carry the player
- One-way plank bridges, spike hazards
- Parallax sky/clouds/hills background
- Dust & sparkle particles, screen shake, positional pickup sounds
- HUD (hearts, score, coins), pause menu (RESUME / QUIT), level-complete screen
- Procedural chiptune soundtrack + synthesized sound effects
- In-game debug toggle (collision shapes + profiler)
- Playable with on-screen touch controls **or** a hardware/Bluetooth keyboard

---

## Project Structure

```
2D-Zone/
├── engine/                          # The game engine (Android library)
│   └── src/main/java/com/twodzone/engine/
│       ├── core/                    # Game, GameView, GameThread, Scene, SceneManager,
│       │                            # EngineConfig, SceneIO (JSON serialization)
│       ├── scene/                   # Node, Node2D, Signal
│       ├── graphics/                # Renderer façade, Camera2D, sprites, tilemaps,
│       │   └── backend/             #   particles, text  ·  RenderBackend, GLBackend
│       │                            #   (OpenGL ES batched), CanvasBackend, EGLWindow
│       ├── physics/                 # PhysicsWorld2D, bodies, Collision, SpatialHash
│       ├── animation/               # AnimationClip, AnimationPlayer, StateMachine
│       ├── input/                   # Input (action map), VirtualControls
│       ├── audio/                   # AudioEngine (positional), WavSynth
│       ├── assets/                  # Assets (texture loading)
│       ├── tween/                   # TweenManager, TweenHandle
│       ├── ui/                      # UIButton, UIPanel
│       ├── util/                    # Pool
│       └── debug/                   # DebugOverlay (profiler)
└── sample/                          # The complete sample game
    └── src/main/java/com/twodzone/sample/
        ├── MainActivity.kt          # Fullscreen immersive host activity
        ├── PlatformerGame.kt        # Game subclass: config, assets, key bindings
        ├── LevelData.kt             # The level, built as a character grid
        ├── gfx/                     # PixelArt + GameAssets (all art, generated)
        ├── audio/                   # GameAudio + Chiptune (all sound, synthesized)
        ├── entities/                # Player, Enemy, Coin, PhysicsCrate, MovingPlatform,
        │                            # Checkpoint, GoalFlag, GameFX
        ├── scenes/                  # MenuScene, LevelScene, PauseMenu, WinScene
        └── ui/                      # Hud
```

---

## Building & Running

Requirements: **Android Studio** (Hedgehog or newer) with Android SDK 34.

1. Open the project root in Android Studio and let Gradle sync
   (Android Studio will provision the Gradle wrapper automatically, or run `gradle wrapper` once).
2. Select the `sample` run configuration.
3. Press **Run** on an emulator or device (min SDK 24, landscape).

Command line (with a local Gradle ≥ 8.2):

```bash
gradle :sample:assembleDebug
adb install sample/build/outputs/apk/debug/sample-debug.apk
```

### Controls

| Action | Touch | Keyboard |
|---|---|---|
| Move | Left-side virtual joystick | A / D or arrow keys |
| Jump | **A** button (or joystick up) | Space / W / Up |
| Attack | **B** button | J / X |
| Pause | **II** button | Back / P |
| Debug (profiler + collision shapes) | **D** button | F1 |

---

## Using the Engine in Your Own Game

```kotlin
class MyGame : Game() {
    override fun onCreate() {
        config.virtualWidth = 480            // your virtual resolution
        config.virtualHeight = 270
        config.renderBackend = RenderAPI.AUTO // GPU with Canvas fallback

        input.bindKey("jump", KeyEvent.KEYCODE_SPACE)

        sceneManager.switch(MyScene())
    }
}

class MyScene : Scene("Level") {
    override fun onEnter() {
        val hero = object : KinematicBody2D("Hero") {
            override fun process(delta: Float) {
                velocity.x = game.input.axis("left", "right") * 150f
                velocity.y += physics.gravityY * delta
                if (isOnFloor && game.input.isActionJustPressed("jump")) {
                    velocity.y = -350f
                }
            }
        }
        hero.shape = CollisionShape.Box(5f, 7f)
        addChild(hero)

        // Keyframe animation on any property:
        val clip = AnimationClip("hover", duration = 2f)
        clip.addTrack({ v -> hero.position.y = v }, 0f to 200f, 1f to 180f, 2f to 200f)
        (AnimationPlayer().addClip(clip).also { addChild(it) }).play("hover")

        val cam = Camera2D("Camera")
        cam.target = hero
        addChild(cam)
        camera = cam

        val controls = VirtualControls()      // on-screen joystick + buttons
        controls.addButton("jump", "A", 430f, 212f, 25f)
        addChild(controls)
    }
}
```

Host it in an Activity:

```kotlin
val view = GameView(this, MyGame())
setContentView(view)
```

### Engine design notes

- **Two renderers, one API** — `Renderer` is a façade over `RenderBackend`. The OpenGL backend
  batches quads (position/uv/premultiplied-color vertices, ES 2.0 shaders) and flushes only on
  texture changes; text is rasterized to textures and cached. If EGL cannot initialize, the engine
  silently falls back to the Canvas backend and the game keeps running.
- **Virtual resolution** — all game logic and UI work in virtual pixels; the renderer maps them
  onto any screen with uniform scaling and letterboxing (`ResizeMode.FIT`) or cropping
  (`ResizeMode.STRETCH`).
- **Fixed timestep** — `process(delta)` runs at `config.fixedStepHz` (default 60 Hz) regardless of
  device framerate; rendering runs as fast as `config.targetFps` allows.
- **Thread safety** — input events arrive on the Android UI thread and are queued; the engine
  dispatches them on the game thread, so all game state is single-threaded.
- **Physics** — kinematic bodies move with `moveAndSlide` semantics every step (set `velocity`,
  read `isOnFloor` / `hits`), and push dynamic bodies they run into; `RigidBody2D`s get gravity,
  impulses, friction and restitution resolved through a spatial-hash broadphase;
  `StaticBody2D`s with a velocity act as mover platforms and carry riders.
- **Signals** — `Area2D.bodyEntered` / `bodyExited`, `AnimatedSprite2D.animationFinished`,
  `AnimationPlayer.finished`, `UIButton.onClick` … connect with `signal.connect { … }`.
- **Serialization** — `SceneIO.save(node)` / `SceneIO.load(json)` round-trip node trees; register
  your own types with `SceneIO.register("Enemy") { Enemy() }` and custom fields via
  `SerializableNode`.
- **Debug** — press **F1** in-game (or set `config.debugPhysics`) for collision shapes and the
  profiler overlay: fps, backend, draw calls, physics bodies, update/render milliseconds.

---

## Verifying the Build

The entire codebase compiles cleanly with the Kotlin compiler against `android.jar` (API 34):

```
kotlinc-jvm -classpath android.jar -jvm-target 17 \
  engine/src/main/java sample/src/main/java
→ zero errors
```

---

## License

MIT — see [LICENSE](LICENSE).
