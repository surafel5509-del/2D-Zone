# 2D-Zone — A Complete 2D Game Engine for Android, Built From Scratch in Kotlin

**2D-Zone** is a professional, full working 2D game engine for Android written in Kotlin **from scratch** —
no Unity, no Godot, no libGDX, no game-maker templates. It is a real engine (game loop, renderer,
physics, scene graph, tilemaps, input, audio, particles, tweening, camera, UI, debugging) and it
ships with a **complete playable pixel platformer** built entirely on top of it to prove every
system works.

Everything is generated procedurally at runtime — the pixel-art sprites, the tiles, the sound
effects and the chiptune music are all synthesized by code. **Zero binary assets.**

---

## Feature Overview

### Engine (`:engine`)

| System | What you get |
|---|---|
| **Game loop** | Dedicated render thread, fixed-timestep simulation with accumulator, frame limiter, FPS metering |
| **Rendering** | Canvas backend with virtual resolution (480×270, letterboxed), camera transform, z-index draw ordering, screen-space (HUD) pass, texture regions, sprite flipping/tinting/rotation |
| **Scene graph** | Godot-style `Node` / `Node2D` tree with transforms (position/rotation/scale), lifecycle (`onReady`, `process`, `onRemoved`), `queueFree`, scene stack with pause overlays |
| **Physics** | Custom 2D solver: gravity, `moveAndSlide` for kinematic bodies (platformer-grade: coyote-ready floor snap, one-way platforms, moving-platform carrying), impulse resolution with friction & restitution for rigid bodies, AABB + circle shapes, sensor `Area2D` with enter/exit signals, raycasts |
| **Tilemaps** | `TileSet` + `TileMap` with solid / one-way / hazard tiles, viewport-culled drawing, physics collision queries |
| **Camera** | Target following with smoothing, world limits, screen shake |
| **Input** | Action-based input map (like Godot), key bindings, touch handling, engine-rendered virtual joystick + action buttons, thread-safe event queue (UI thread → game thread) |
| **Audio** | Low-latency `SoundPool` SFX + `MediaPlayer` music, and a **WAV synthesizer** (`WavSynth`) to generate sounds and music procedurally |
| **Particles** | Pooled particle emitter with size/color/lifetime curves, gravity, spin |
| **Tweening** | Easing library (quad/cubic/back/elastic/bounce/…), tween manager, delayed calls |
| **UI** | Screen-space `UIButton`, `UIPanel`, `TextLabel` for HUDs and menus |
| **Parallax** | Infinite tiling parallax layers with per-axis scroll factors |
| **Debug** | FPS/draw-call/body-count overlay, collision-shape rendering toggle |

### Sample game (`:sample`)

A full platformer — the proof that the engine is real:

- Run, jump (variable height, coyote time, jump buffering), melee attack
- Enemy blobs with patrol + chase AI, stompable, edge detection via raycasts
- Coins, hearts/health, knockback + invulnerability frames, death & checkpoint respawn
- Moving platforms (horizontal + vertical) that carry the player
- One-way plank bridges, spike hazards
- Parallax sky/clouds/hills background
- Dust & sparkle particles, screen shake
- HUD (hearts, score, coins), pause menu (RESUME / QUIT), level-complete screen
- Procedural chiptune soundtrack + synthesized sound effects
- Playable with on-screen touch controls **or** a hardware/Bluetooth keyboard

---

## Project Structure

```
2D-Zone/
├── engine/                          # The game engine (Android library)
│   └── src/main/java/com/twodzone/engine/
│       ├── core/                    # Game, GameView, GameThread, Scene, SceneManager, EngineConfig
│       ├── scene/                   # Node, Node2D, Signal
│       ├── graphics/                # Renderer, Camera2D, Sprite2D, AnimatedSprite2D, TileMap,
│       │                            # SpriteSheet, ParallaxLayer, ParticleSystem2D, TextLabel, Texture
│       ├── physics/                 # PhysicsWorld2D, Body2D (static/kinematic/rigid/area), Collision
│       ├── input/                   # Input (action map), VirtualControls (touch stick + buttons)
│       ├── audio/                   # AudioEngine (SoundPool + MediaPlayer), WavSynth
│       ├── assets/                  # Assets (texture loading)
│       ├── tween/                   # TweenManager, TweenHandle
│       ├── ui/                      # UIButton, UIPanel
│       └── debug/                   # DebugOverlay
└── sample/                          # The complete sample game
    └── src/main/java/com/twodzone/sample/
        ├── MainActivity.kt          # Fullscreen immersive host activity
        ├── PlatformerGame.kt        # Game subclass: config, assets, key bindings
        ├── LevelData.kt             # The level, built as a character grid
        ├── gfx/                     # PixelArt + GameAssets (all art, generated)
        ├── audio/                   # GameAudio + Chiptune (all sound, synthesized)
        ├── entities/                # Player, Enemy, Coin, MovingPlatform, Checkpoint, GoalFlag, GameFX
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

---

## Using the Engine in Your Own Game

```kotlin
class MyGame : Game() {
    override fun onCreate() {
        config.virtualWidth = 480        // your virtual resolution
        config.virtualHeight = 270

        input.bindKey("jump", KeyEvent.KEYCODE_SPACE)

        sceneManager.switch(MyScene())
    }
}

class MyScene : Scene("Level") {
    override fun onEnter() {
        val hero = object : KinematicBody2D("Hero") {
            override fun process(delta: Float) {
                velocity.x = game.input.axis("left", "right") * 150f
                velocity.y += physics.gravityY * delta          // gravity for kinematics
                if (isOnFloor && game.input.isActionJustPressed("jump")) {
                    velocity.y = -350f
                }
            }
        }
        hero.shape = CollisionShape.Box(5f, 7f)
        addChild(hero)

        val cam = Camera2D("Camera")
        cam.target = hero
        addChild(cam)
        camera = cam

        val controls = VirtualControls()          // on-screen joystick + buttons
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

- **Virtual resolution** — all game logic and UI work in virtual pixels; the renderer maps them
  onto any screen with uniform scaling and letterboxing (`ResizeMode.FIT`) or cropping
  (`ResizeMode.STRETCH`).
- **Fixed timestep** — `process(delta)` runs at `config.fixedStepHz` (default 60 Hz) regardless of
  device framerate; rendering runs as fast as `config.targetFps` allows.
- **Thread safety** — input events arrive on the Android UI thread and are queued; the engine
  dispatches them on the game thread, so all game state is single-threaded.
- **Physics** — kinematic bodies are moved with `moveAndSlide` semantics every step (set
  `velocity`, read `isOnFloor` / `hits`); dynamic `RigidBody2D`s get gravity, impulses, friction
  and restitution; `StaticBody2D`s with a velocity act as mover platforms and carry riders.
- **Signals** — `Area2D.bodyEntered` / `bodyExited`, `AnimatedSprite2D.animationFinished`,
  `UIButton.onClick` … connect with `signal.connect { … }`.
- **Debug** — set `config.debugOverlay = true` and add a `DebugOverlay` node, or
  `config.debugPhysics = true` to draw every collision shape.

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
