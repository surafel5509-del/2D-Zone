# 2D-Zone Architecture

## Layers

```
┌────────────────────────────────────────────────────────────┐
│ sample/  — the game: scenes, entities, art, audio, level   │
├────────────────────────────────────────────────────────────┤
│ engine/  — reusable engine                                 │
│  core     Game loop, scenes, viewport config               │
│  scene    Node tree (scene graph + signals)                │
│  graphics Renderer, camera, sprites, tilemaps, particles   │
│  physics  Solver: move-and-slide, impulses, areas, rays    │
│  input    Action map, keys, touches, virtual controls      │
│  audio    SoundPool + MediaPlayer + WAV synthesizer        │
│  ui       Screen-space widgets                             │
│  tween    Easing + tween manager                           │
│  debug    Stats overlay                                    │
└────────────────────────────────────────────────────────────┘
```

## Frame Lifecycle

```
GameThread (fixed timestep, default 60 Hz)
 └─ Game.tickUpdate(dt)
     ├─ Input.dispatchPending()        // UI-thread events → game thread
     ├─ TweenManager.update(dt)
     ├─ SceneManager.update(dt)        // top scene; stops below a pauseBelow scene
     │   └─ Scene.tick(dt)
     │       ├─ Node.runProcess(dt)    // scene.process + children (game logic)
     │       ├─ PhysicsWorld2D.step(dt)
     │       │   ├─ movers (static bodies with velocity)
     │       │   ├─ kinematics → moveAndSlide(velocity*dt)
     │       │   ├─ rigid bodies → integrate + impulse resolution
     │       │   └─ areas → overlap diff → bodyEntered/bodyExited signals
     │       ├─ Camera2D.updateCamera(dt)   // follow + limits + shake
     │       └─ flush queueFree()
     └─ Input.endFrame()               // clears just-pressed edges
 └─ Game.tickRender(canvas)
     └─ Scene.renderScene()
         ├─ drawDeviceBackground
         ├─ world pass (camera transform, z-sorted)
         └─ screen pass (HUD/UI transform, z-sorted)
```

## Coordinate System & Transforms

- World space: y grows **downward** (Android canvas convention), units = pixels at virtual scale.
- Virtual screen: `config.virtualWidth × virtualHeight` (default 480×270).
- Device screen: mapped with uniform scale + letterbox (`Renderer.setScreenSize`).
- `Node2D` stores local `position`, `rotation`, `scale`; globals are derived through the parent chain.
- `screenSpace = true` nodes draw in virtual screen coordinates (HUD), everything else goes through
  the camera.

## Physics Model

| Body | Movement | Collides with |
|---|---|---|
| `StaticBody2D` | fixed, or `velocity` → mover platform | (immovable) |
| `KinematicBody2D` | `velocity`, moved by `moveAndSlide` each step | statics, tiles, rigid bodies |
| `RigidBody2D` | integrated with gravity/impulses | everything solid |
| `Area2D` | never moves | detects bodies (signals only) |

`moveAndSlide` is axis-separated with:
- precise clamping to contact + epsilon,
- one-way platforms (only block when falling onto their top),
- mover-platform carry-over via `groundVelocity`,
- floor snap (≤ 4 px) so characters stay glued to descending platforms and slopes of tiles,
- per-move `hits` list with contact normals.

Collision layers: bodies have `layer` / `mask` bitmasks; two bodies interact only when both
`a.layer & b.mask` and `b.layer & a.mask` are non-zero. Tile collision applies to all bodies.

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
- Alternate renderer: implement against the `Renderer` façade (the Canvas backend is isolated there).
