# 2D-Zone v3 — A Professional 2D Game Engine for Android, Built From Scratch in Kotlin

[![CI](https://github.com/surafel5509-del/2D-Zone/actions/workflows/ci.yml/badge.svg)](https://github.com/surafel5509-del/2D-Zone/actions/workflows/ci.yml)

**2D-Zone** is a professional, full working 2D game engine for Android written in Kotlin **from scratch** —
no Unity, no Godot, no libGDX, no game-maker templates. It is a real engine (GPU renderer, game loop,
physics, scene graph, tilemaps, input, audio, particles, animation, tweening, camera, UI, combat,
AI, tooling, debugging) and it ships with a **complete playable pixel platformer** built entirely on
top of it to prove every system works.

Everything is generated procedurally at runtime — the pixel-art sprites, the tiles, the sound
effects and the chiptune music are all synthesized by code. **Zero binary assets.**

---

## What's new in v3

- **Combat framework** — `Health` (damage/heal with signals), `Hitbox` / `Hurtbox` pairs with
  automatic contact detection and retrigger control; the sample player and enemies fight through it
- **Enemy AI** — `PathFinder` (A\* grid pathfinding) and `Steering2D` (seek, flee, arrive, wander);
  the new **Chaser** enemy routes around terrain to hunt the player
- **Developer console** — `Console` + `DevConsole`: an in-game command console (open with **\`** or
  the debug **C** button) with typed commands: `god`, `heal`, `tp`, `spawn`, `timescale`, `zoom`,
  `gravity`, `speed`, `fps`, `shot`, `lang`, …
- **Profiling tools** — `PerfGraph` (frame-time graph with budget line and spike markers),
  `InputViewer` (live key/touch/action state), `Screenshot` (PixelCopy capture to Pictures)
- **In-game level editor** — `TileEditor` engine tool + a full `EditorScene` in the sample: paint
  terrain with a palette, pan with two fingers, save to persistent storage, play instantly
- **i18n & saves** — `Locale` (plural-aware translations; English + Amharic shipped),
  `SaveSystem` (typed key-value persistence; best score + language are remembered)
- **Audio buses** — MASTER / SFX / MUSIC / UI mixer buses with independent volume
- **More tools for game makers** — `TextureAtlas` packer, `NinePatch`, `Curve` (hermite/bezier),
  `Timer` node

## What's new in v2

- **GPU rendering** — OpenGL ES 2.0 backend with automatic sprite batching and a Canvas fallback
- **Frame profiler** — per-phase update/render timings, draw-call and body counters
- **Keyframe animation** — `AnimationClip` / `AnimationPlayer`, `StateMachine` FSM
- **JSON scene serialization** — `SceneIO` node trees with a pluggable type registry
- **Physics broadphase** — spatial-hash grid; kinematic bodies push rigid **physics crates**
- **Object pool**, **positional audio**, smoothed profiler stats

---

## Feature Overview

### Engine (`:engine`)

| System | What you get |
|---|---|
| **Rendering** | OpenGL ES 2.0 batched backend + Canvas fallback, virtual resolution (480×270, letterboxed), camera transform, z-index ordering, screen-space (HUD) pass, texture regions, tint/flip/rotate |
| **Game loop** | Dedicated render thread, fixed-timestep simulation with accumulator, frame limiter, per-phase timing stats |
| **Scene graph** | Godot-style `Node` / `Node2D` tree with transforms, lifecycle (`onReady`, `process`, `onRemoved`), `queueFree`, scene stack with pause overlays, JSON save/load (`SceneIO`) |
| **Physics** | Custom 2D solver: `moveAndSlide` (one-way platforms, mover carrying, floor snap, rigid pushing), impulse resolution with friction & restitution, spatial-hash broadphase, `Area2D` sensors with signals (body↔body **and** area↔area), raycasts, layer masks |
| **Gameplay** | `Health` component, `Hitbox`/`Hurtbox` combat pair, `Timer` node |
| **AI** | `PathFinder` (A\*), `Steering2D` (seek/flee/arrive/wander) |
| **Animation** | Keyframe `AnimationClip`/`AnimationPlayer` with easings, `StateMachine` FSM |
| **Tilemaps** | `TileSet` + `TileMap` with solid / one-way / hazard tiles, viewport culling, physics queries |
| **Camera** | Target following with smoothing, world limits, screen shake |
| **Input** | Action map, key bindings, key listeners, thread-safe UI→game-thread event queue, engine-rendered virtual joystick + buttons |
| **Audio** | SoundPool SFX + MediaPlayer music, `WavSynth` procedural synthesis, MASTER/SFX/MUSIC/UI buses, positional playback with pan |
| **Particles** | Pooled emitter with size/color/lifetime curves, gravity, spin |
| **Tweening** | Easing library (quad/cubic/back/elastic/bounce/…), tween manager, delayed calls, `Curve` keyframe curves |
| **UI** | Screen-space `UIButton`, `UIPanel`, `TextLabel` |
| **Parallax** | Infinite tiling parallax layers with per-axis scroll factors |
| **Tools** | `Console`/`DevConsole` command console, `PerfGraph`, `InputViewer`, `Screenshot`, `TileEditor` level painter |
| **Data** | `Locale` i18n, `SaveSystem` key-value store |
| **Debug** | Profiler overlay (fps, ms, draws, bodies), collision-shape rendering |
| **Utilities** | Object pool, spatial hash, 2D matrix math, `TextureAtlas`, `NinePatch`, signals |

### Sample game (`:sample`)

A full platformer — the proof that the engine is real:

- Run, jump (variable height, coyote time, jump buffering), melee attack
- Enemy blobs with patrol + chase AI, stompable, edge detection via raycasts
- **Chaser** enemies that A\*-path around terrain to hunt the player
- Combat via the engine's `Health` / `Hitbox` / `Hurtbox` framework (contact damage, stomps)
- **Physics crates** — push them by walking into them, launch them with attacks
- Coins, hearts/health, knockback + invulnerability frames, death & checkpoint respawn
- Moving platforms (horizontal + vertical) that carry the player
- One-way plank bridges, spike hazards
- Parallax sky/clouds/hills background
- Dust & sparkle particles, screen shake, positional pickup sounds
- HUD (hearts, score, coins), pause menu (RESUME / QUIT), level-complete screen
- **In-game level editor** (from the menu): paint terrain, save, play your level
- **Developer console** with game commands, live profiler + input viewer
- **English + Amharic** localization, persistent **best score**
- Procedural chiptune soundtrack + synthesized sound effects
- Playable with on-screen touch controls **or** a hardware/Bluetooth keyboard

---

## Project Structure

```
2D-Zone/
├── engine/                          # The game engine (Android library)
│   └── src/main/java/com/twodzone/engine/
│       ├── core/                    # Game, GameView, GameThread, Scene, SceneManager,
│       │                            # EngineConfig, SceneIO, Locale, SaveSystem
│       ├── scene/                   # Node, Node2D, Signal
│       ├── graphics/                # Renderer façade, Camera2D, sprites, tilemaps,
│       │   └── backend/             #   particles, text, TextureAtlas, NinePatch
│       │                            #   RenderBackend, GLBackend (OpenGL ES batched),
│       │                            #   CanvasBackend, EGLWindow
│       ├── physics/                 # PhysicsWorld2D, bodies, Collision, SpatialHash
│       ├── gameplay/                # Health, Hitbox, Hurtbox, Timer
│       ├── ai/                      # PathFinder (A*), Steering2D
│       ├── animation/               # AnimationClip, AnimationPlayer, StateMachine
│       ├── input/                   # Input (action map), VirtualControls
│       ├── audio/                   # AudioEngine (buses, positional), WavSynth
│       ├── assets/                  # Assets (texture loading)
│       ├── tween/                   # TweenManager, TweenHandle
│       ├── math/                    # Vector2, Rect2, Mathf, Easing, Curve
│       ├── ui/                      # UIButton, UIPanel
│       ├── tools/                   # Console, DevConsole, PerfGraph, InputViewer,
│       │                            # Screenshot, TileEditor
│       ├── util/                    # Pool
│       └── debug/                   # DebugOverlay (profiler)
└── sample/                          # The complete sample game
    └── src/main/java/com/twodzone/sample/
        ├── MainActivity.kt          # Fullscreen immersive host activity
        ├── PlatformerGame.kt        # Game subclass: config, assets, key bindings
        ├── LevelData.kt             # The level, built as a character grid
        ├── LevelStore.kt            # Level persistence (custom levels from the editor)
        ├── LevelTiles.kt            # Shared tile set + legend
        ├── I18n.kt                  # Locale tables (English / Amharic)
        ├── ConsoleCommands.kt       # Dev-console command registration
        ├── gfx/                     # PixelArt + GameAssets (all art, generated)
        ├── audio/                   # GameAudio + Chiptune (all sound, synthesized)
        ├── entities/                # Player, Enemy, Chaser, Coin, PhysicsCrate,
        │                            # MovingPlatform, Checkpoint, GoalFlag, GameFX
        ├── scenes/                  # MenuScene, LevelScene, EditorScene, PauseMenu, WinScene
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

### Tests & CI

Every push runs the **GitHub Actions** workflow ([`.github/workflows/ci.yml`](.github/workflows/ci.yml)):
it executes the engine unit test suite and builds the sample APK, which you can
download from the workflow's **artifacts** (`2D-Zone-debug-apk`).

The engine ships with unit tests for the core systems — math (`Vector2`, `Mathf`,
`Rect2`, `Curve`, `Easing`), collision (`Collisions`, `SpatialHash`), AI
(`PathFinder`, `Steering2D`), gameplay (`Health`), data (`Locale`, `Pool`) — 68
tests in `engine/src/test/java`. Run them locally with:

```bash
gradle :engine:testDebugUnitTest
```

### Controls

| Action | Touch | Keyboard |
|---|---|---|
| Move | Left-side virtual joystick | A / D or arrow keys |
| Jump | **A** button (or joystick up) | Space / W / Up |
| Attack | **B** button | J / X |
| Pause | **II** button | Back / P |
| Debug (profiler + collision shapes) | **D** button | F1 |
| Developer console | **C** button (in debug mode) | **\`** (grave) |

---

## Developer Console

Press **\`** (grave) anywhere — the menu, the level, the editor — or tap **C** in debug mode.
Commands in the sample:

| Command | Effect |
|---|---|
| `god` | toggle invulnerability |
| `heal` / `kill` | restore / remove player health |
| `tp x y` | teleport the player |
| `spawn coin \| enemy \| chaser \| crate` | spawn entities next to the player |
| `speed 2` | player speed multiplier |
| `timescale 0.5` | slow motion |
| `zoom 1.5`, `gravity 500` | camera zoom, world gravity |
| `debug` | toggle the profiler/collision overlay |
| `fps` | frame statistics |
| `shot` | save a screenshot (PixelCopy, API 26+) |
| `lang en \| am` | switch language live |
| `help`, `clear` | list commands, clear output |

Adding commands to your own game takes one line:

```kotlin
game.console.register("fly", "Toggle flight") { args ->
    player.flying = !player.flying
    "flying=${player.flying}"
}
```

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

        // Combat-ready: health + hurtbox
        hero.addChild(Hurtbox("Hurt").also { it.shape = CollisionShape.Box(5f, 7f) })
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
  device framerate; rendering runs as fast as `config.targetFps` allows. `game.timeScale` scales
  delta for slow motion.
- **Thread safety** — input events arrive on the Android UI thread and are queued; the engine
  dispatches them on the game thread, so all game state is single-threaded.
- **Physics** — kinematic bodies move with `moveAndSlide` semantics every step (set `velocity`,
  read `isOnFloor` / `hits`), and push dynamic bodies they run into; `RigidBody2D`s get gravity,
  impulses, friction and restitution resolved through a spatial-hash broadphase;
  `StaticBody2D`s with a velocity act as mover platforms and carry riders.
- **Combat** — give a character `Health`, add `Hurtbox` nodes to the defender and `Hitbox` nodes
  to the attacker; the physics world detects hitbox↔hurtbox overlaps and fires `hurtbox.hit`.
- **Signals** — `Area2D.bodyEntered` / `bodyExited`, `Hurtbox.hit`, `Health.died`,
  `AnimatedSprite2D.animationFinished`, `AnimationPlayer.finished`, `UIButton.onClick` … connect
  with `signal.connect { … }`.
- **Serialization** — `SceneIO.save(node)` / `SceneIO.load(json)` round-trip node trees; register
  your own types with `SceneIO.register("Enemy") { Enemy() }` and custom fields via
  `SerializableNode`. `SaveSystem` handles simple typed key-value persistence.
- **Debug** — press **F1** in-game (or set `config.debugPhysics`) for collision shapes and the
  profiler overlay; press **\`** for the command console.

---

## Verifying the Build

The entire codebase compiles cleanly with the Kotlin compiler against `android.jar` (API 34):

```
kotlinc-jvm -classpath android.jar -jvm-target 17 \
  engine/src/main/java sample/src/main/java
→ zero errors (158 classes)
```

---

## License

MIT — see [LICENSE](LICENSE).
