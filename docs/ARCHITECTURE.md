# 2D-Zone Architecture

## Layers

```
┌────────────────────────────────────────────────────────────────┐
│ sample/  — the game: scenes, entities, art, audio, level       │
├────────────────────────────────────────────────────────────────┤
│ engine/  — reusable engine                                     │
│  core       Game loop, scenes, viewport config, SceneIO        │
│  scene      Node tree (scene graph + signals)                  │
│  graphics   Renderer façade, camera, sprites, tilemaps, FX     │
│   backend   RenderBackend · GLBackend (batched GLES2) ·        │
│             CanvasBackend (software fallback) · EGLWindow      │
│  physics    Solver: move-and-slide, impulses, areas, rays,     │
│             spatial-hash broadphase                            │
│  gameplay   Health, Hitbox/Hurtbox combat pair, Timer node     │
│  ai         PathFinder (A*), Steering2D behaviors              │
│  animation  Keyframe AnimationClip/Player, StateMachine        │
│  input      Action map, keys, touches, virtual controls        │
│  audio      SoundPool + MediaPlayer + WAV synth + buses +      │
│             positional playback                                │
│  core+data  Locale (i18n), SaveSystem (key-value store)        │
│  tools      Console/DevConsole, PerfGraph, InputViewer,        │
│             Screenshot, TileEditor                             │
│  ui         Screen-space widgets                               │
│  tween      Easing + tween manager                             │
│  math       Vector2, Rect2, Mathf, Easing, Curve               │
│  util       Object pool                                        │
│  debug      Profiler overlay                                   │
└────────────────────────────────────────────────────────────────┘
```

## Frame Lifecycle

```
GameThread (fixed timestep, default 60 Hz)
 ├─ Game.tickUpdate(dt)                    [timed → stats.updateMs]
 │   ├─ Input.dispatchPending()            // UI-thread events → game thread
 │   ├─ TweenManager.update(dt)
 │   ├─ SceneManager.update(dt)            // top scene; stops below a pauseBelow scene
 │   │   └─ Scene.tick(dt)
 │   │       ├─ Node.runProcess(dt)        // scene.process + children (game logic)
 │   │       ├─ PhysicsWorld2D.step(dt)
 │   │       │   ├─ movers (static bodies with velocity)
 │   │       │   ├─ broadphase rebuild (spatial hash)
 │   │       │   ├─ kinematics → moveAndSlide(velocity*dt) + rigid pushing
 │   │       │   ├─ rigid bodies → integrate + broadphase-paired impulses
 │   │       │   └─ areas → overlap diff (body↔body & area↔area)  │
│   │       │       → bodyEntered/bodyExited + Hurtbox.hit       │
 │   │       ├─ Camera2D.updateCamera(dt)  // follow + limits + shake
 │   │       └─ flush queueFree()
 │   └─ Input.endFrame()                   // clears just-pressed edges
 └─ Game.tickRenderFrame()                 [timed → stats.renderMs]
     └─ Scene.renderScene()
         ├─ drawDeviceBackground
         ├─ world pass (camera transform, z-sorted)
         └─ screen pass (HUD/UI transform, z-sorted)
```

## Rendering Backends

`Renderer` is a façade; all drawing goes to a `RenderBackend`:

| | GLBackend | CanvasBackend |
|---|---|---|
| API | OpenGL ES 2.0 via EGL14 | android.graphics.Canvas |
| Batching | Indexed quads/triangles, flush on texture change | n/a |
| Text | Rasterized once → cached GL textures | drawText |
| Blend | Premultiplied alpha (vertex colors premultiplied) | Paint alpha |
| Selection | `RenderAPI.AUTO`/`OPENGL` | fallback or `RenderAPI.CANVAS` |

The EGL context/surface lives in `EGLWindow`; the context survives surface recreation and only the
window surface is rebuilt. GL resources (shaders, textures, caches) are created lazily on the game
thread at the first frame.

## Coordinate System & Transforms

- World space: y grows **downward** (Android canvas convention), units = pixels at virtual scale.
- Virtual screen: `config.virtualWidth × virtualHeight` (default 480×270).
- Device screen: mapped with uniform scale + letterbox (`Renderer.setScreenSize`).
- `Node2D` stores local `position`, `rotation`, `scale`; globals are derived through the parent chain.
- `screenSpace = true` nodes draw in virtual screen coordinates (HUD), everything else goes through
  the camera. GL transforms are composed CPU-side (`Matrix32`) and baked into batched vertices.

## Physics Model

| Body | Movement | Collides with |
|---|---|---|
| `StaticBody2D` | fixed, or `velocity` → mover platform | (immovable) |
| `KinematicBody2D` | `velocity`, moved by `moveAndSlide` each step | statics, tiles, rigid bodies (pushes them) |
| `RigidBody2D` | integrated with gravity/impieces | everything solid |
| `Area2D` | never moves | detects bodies (signals only) |

`moveAndSlide` is axis-separated with:
- precise clamping to contact + epsilon,
- one-way platforms (only block when falling onto their top),
- mover-platform carry-over via `groundVelocity`,
- floor snap (≤ 4 px) so characters stay glued to descending platforms,
- dynamic-body push transfer (kinematic → rigid velocity),
- per-move `hits` list with contact normals.

Pair finding uses `SpatialHash` (uniform grid, rebuilt twice per step around integration).
Collision layers: bodies have `layer` / `mask` bitmasks; tile collision applies to all bodies.

## Animation

- `AnimationClip` = named tracks of `(time, value)` keyframes with per-key easing, applied through
  `(Float) -> Unit` setters — drive any property (positions, alpha, custom fields).
- `AnimationPlayer` is a `Node` that plays clips (loop/ping speed, `finished` signal).
- `StateMachine` is a plain FSM (states with enter/update/exit + conditional transitions) for
  player/AI logic.

## Combat & Gameplay

`gameplay/` provides the pieces of a combat system, decoupled from any game:

- **`Health`** — a plain component (not a node): `damage(n)`, `heal(n)`, `kill()`, `reset()`
  with `changed(current)` and `died` signals.
- **`Hitbox`** — an `Area2D` dealing damage (layer 64 by convention), with an `enabled` flag.
- **`Hurtbox`** — an `Area2D` receiving damage (layer 128). The physics world's area↔area pass
  detects hitbox/hurtbox overlaps and fires `hurtbox.hit(hitbox)`; retriggering only happens after
  the hitbox leaves and re-enters.
- **`Timer`** — a node that counts down and fires a `timeout` signal (`start`, `stop`, `reset`,
  `repeat`).

## AI

- **`PathFinder`** — A\* over a tile grid (`findPath` returns a column/row waypoint list, capped by
  `maxNodes`). Constructed with an `isBlocked(col, row)` predicate, so it works with any grid.
- **`Steering2D`** — velocity steering behaviors: `seek`, `flee`, `arrive` (with slow radius),
  `wander`, and `limit` (speed clamp).

The sample's `Chaser` combines both: it re-paths with A\* toward the player every ~0.5 s and
follows waypoints with `arrive` steering.

## Tooling (`tools/`)

- **`Console`** — command registry: `register(name, help) { args -> result }`, `execute(line)`,
  `log()`, `output` history, quick-command chips.
- **`DevConsole`** — an engine-drawn console overlay (toggle key, command input, scrollable
  output, tappable quick commands).
- **`PerfGraph`** — rolling frame-time graph with a budget line and spike markers, fed from
  `GameStats.frameMs`.
- **`InputViewer`** — live key/touch/action state display.
- **`Screenshot`** — PixelCopy capture (API 26+) of the `GameView` surface to a PNG in the app's
  external Pictures directory.
- **`TileEditor`** — paints a `TileMap` from touch (drag to paint, two-finger drag pans the
  camera); emits `painted(col, row, id)`.

## Localization & Saves

- **`Locale`** — translation tables per language with `tr(key)` / `tr(key, n)` (plural forms),
  fallback language, live language switching. The sample ships English + Amharic.
- **`SaveSystem`** — typed key-value persistence over `SharedPreferences`
  (`getString/putInt/putJSON/…`).

## Serialization

`SceneIO` round-trips node trees to `org.json` documents: type name (via a registered factory),
transform, visibility and children; nodes implementing `SerializableNode` persist custom fields
(tilemap grids + tilesets, sprite asset keys, labels, UI widgets, script code, body shapes).
Visual assets resolve at load time through `AssetRegistry` by string key, so scenes stay pure text.

## Scripting (`com.twodzone.engine.script`)

- **`ZScript`** — tokenizer + recursive-descent parser for the ZScript language
  (events `ready/update/hit/timer`, statements `var/set/add, speed, vel, jump, gravity,
  pos, flip, face, anim, sound, print, wait, free`, conditions `wall/floor/ceiling/edge/
  keys/player_near/...` and comparisons).
- **`ScriptVM`** — the interpreter: the `ScriptHost` entity contract, `ScriptRuntime`
  with per-event handlers, variables and `wait` sleep/resume.
- **`ScriptNode`** — a serializable `KinematicBody2D` that executes a script; its
  `Hurtbox` child forwards `hit` events.

## The Editor (`com.twodzone.editor`, `:editor` APK)

A Godot-style 2D editor at virtual 1280×720 built with the engine UI toolkit:
`EditorApp` (boot + demo-project generation), `EditorSession` (detached tree,
selection, tools, JSON-snapshot undo/redo, `filesDir/z2project/scenes` persistence),
`EditorTypes` (creatable type registry + inspector section model), dock panels
(`Toolbar` with menu/tools/play-pause-stop/undo-redo, `SceneTreePanel` with
per-type icons + visibility eyes, `InspectorPanel` with a node header block and
collapsible drag-scrub sections, `BottomPanel` with Console/Assets/Script/Files
tabs), `EditorViewport` (world grid, origin axes, camera bounds, move/rotate/scale
gizmos, drag with snapping, tile paint/erase, one- and two-finger panning) and
`ViewportHud` (status chip + zoom widget). `PlayScene` runs the saved JSON live
with pause support; `Dialogs` provides modal pickers and input.

## Threading Model

- **Game thread** (`GameThread`): runs updates + rendering. Owns *all* game state.
- **UI thread**: `GameView` receives MotionEvents/KeyEvents and posts them into a lock-free queue
  (`Input.post*`). `Input.dispatchPending()` replays them at the start of each update.
- Signal handlers (button clicks, area enter) therefore always run on the game thread.

## Asset Pipeline

There is none — on purpose. `PixelArt` turns text char-maps into bitmap textures and paints
backgrounds procedurally; `WavSynth` writes 16-bit PCM WAVs (sound effects and a sequenced
chiptune) into the app cache directory at first launch. Everything a shipped game needs can then
be loaded through `Assets` (resource id / file → `Texture`).

## Extending the Engine

- New renderable: subclass `Node2D`, override `draw(Renderer)`.
- New gameplay object: subclass `KinematicBody2D` / `RigidBody2D` / `Area2D`, override `process`.
- New screen: subclass `Scene`, build the tree in `onEnter`.
- Alternate renderer: implement `RenderBackend`.
- Serializable prefab: implement `SerializableNode` and `SceneIO.register` your type.
