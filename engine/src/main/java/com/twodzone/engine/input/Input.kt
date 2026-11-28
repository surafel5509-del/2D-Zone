package com.twodzone.engine.input

/**
 * Receives raw touch events in *virtual screen* coordinates.
 * Return true from [onTouchDown] to consume the event (later listeners skip it).
 * Listeners are dispatched in reverse registration order (last added = topmost).
 */
interface TouchListener {
    fun onTouchDown(pointerId: Int, x: Float, y: Float): Boolean
    fun onTouchMove(pointerId: Int, x: Float, y: Float)
    fun onTouchUp(pointerId: Int)
}

/**
 * Central input state: named *actions* (like Godot's InputMap) fed by key
 * bindings, virtual on-screen controls and game code.
 *
 * Actions have edge semantics: [isActionJustPressed] is true for one frame.
 */
class Input {

    // ------------------------------------------------------------- actions

    private val pressedMap = HashMap<String, Boolean>()
    private val justPressed = HashSet<String>()
    private val justReleased = HashSet<String>()
    private val keyHolds = HashMap<String, Int>()
    private val touchHolds = HashMap<String, Int>()
    private val forced = HashSet<String>()

    fun isActionPressed(action: String): Boolean = pressedMap[action] == true

    fun isActionJustPressed(action: String): Boolean = justPressed.contains(action)

    fun isActionJustReleased(action: String): Boolean = justReleased.contains(action)

    /** Returns -1, 0 or 1 from two opposing actions. */
    fun axis(negativeAction: String, positiveAction: String): Float {
        val p = if (isActionPressed(positiveAction)) 1f else 0f
        val n = if (isActionPressed(negativeAction)) 1f else 0f
        return p - n
    }

    /** Programmatically holds an action (e.g. analog stick thresholds). */
    fun pressAction(action: String) {
        if (forced.add(action)) refresh(action)
    }

    fun releaseAction(action: String) {
        if (forced.remove(action)) refresh(action)
    }

    internal fun holdKey(action: String) {
        keyHolds[action] = (keyHolds[action] ?: 0) + 1
        refresh(action)
    }

    internal fun releaseKey(action: String) {
        val c = (keyHolds[action] ?: 0) - 1
        if (c <= 0) keyHolds.remove(action) else keyHolds[action] = c
        refresh(action)
    }

    internal fun holdTouch(action: String) {
        touchHolds[action] = (touchHolds[action] ?: 0) + 1
        refresh(action)
    }

    internal fun releaseTouch(action: String) {
        val c = (touchHolds[action] ?: 0) - 1
        if (c <= 0) touchHolds.remove(action) else touchHolds[action] = c
        refresh(action)
    }

    private fun refresh(action: String) {
        val now = (keyHolds[action] ?: 0) > 0 ||
            (touchHolds[action] ?: 0) > 0 ||
            forced.contains(action)
        val was = pressedMap[action] == true
        when {
            now && !was -> {
                pressedMap[action] = true
                justPressed.add(action)
            }
            !now && was -> {
                pressedMap[action] = false
                justReleased.add(action)
            }
        }
    }

    /** Clears one-frame edge state. Called by the engine at the end of each update. */
    fun endFrame() {
        justPressed.clear()
        justReleased.clear()
    }

    /** All action names seen so far (bindings, holds, programmatic). */
    fun knownActions(): Set<String> {
        val all = HashSet<String>()
        all.addAll(pressedMap.keys)
        all.addAll(keyHolds.keys)
        all.addAll(touchHolds.keys)
        all.addAll(forced)
        for (list in keyBindings.values) all.addAll(list)
        return all
    }

    // ---------------------------------------------------------------- keys

    private val keyBindings = HashMap<Int, MutableList<String>>()
    private val keysDown = HashSet<Int>()

    /** Binds an Android [android.view.KeyEvent] keycode to an action. */
    fun bindKey(action: String, keyCode: Int) {
        val list = keyBindings.getOrPut(keyCode) { ArrayList() }
        if (!list.contains(action)) list.add(action)
    }

    fun handleKeyDown(keyCode: Int): Boolean {
        for (i in keyListeners.indices.reversed()) {
            if (keyListeners[i].onKeyDown(keyCode)) return true
        }
        if (!keysDown.add(keyCode)) return true   // repeat: already handled
        val actions = keyBindings[keyCode] ?: return false
        for (a in actions) holdKey(a)
        return true
    }

    fun handleKeyUp(keyCode: Int): Boolean {
        for (i in keyListeners.indices.reversed()) {
            if (keyListeners[i].onKeyUp(keyCode)) return true
        }
        if (!keysDown.remove(keyCode)) return false
        val actions = keyBindings[keyCode] ?: return false
        for (a in actions) releaseKey(a)
        return true
    }

    fun clearKeys() {
        for (keyCode in HashSet(keysDown)) handleKeyUp(keyCode)
        keysDown.clear()
    }

    // --------------------------------------------------------- key listeners

    /**
     * Raw key listeners (e.g. the dev console's text input). Dispatched on the
     * game thread after action handling; return true to consume.
     */
    interface KeyListener {
        fun onKeyDown(keyCode: Int): Boolean
        fun onKeyUp(keyCode: Int): Boolean
    }

    private val keyListeners = ArrayList<KeyListener>()

    fun addKeyListener(listener: KeyListener) {
        if (!keyListeners.contains(listener)) keyListeners.add(listener)
    }

    fun removeKeyListener(listener: KeyListener) {
        keyListeners.remove(listener)
    }

    // --------------------------------------------------------------- touch

    private val touchListeners = ArrayList<TouchListener>()
    private val activePointers = HashSet<Int>()

    /**
     * Thread-safe input event queue. The [com.twodzone.engine.core.GameView]
     * posts raw events from the Android UI thread here; the engine dispatches
     * them on the game loop thread ([dispatchPending]) so all game state stays
     * single-threaded.
     */
    private sealed class PendingEvent {
        class Down(val id: Int, val x: Float, val y: Float) : PendingEvent()
        class Move(val id: Int, val x: Float, val y: Float) : PendingEvent()
        class Up(val id: Int) : PendingEvent()
        object Cancel : PendingEvent()
        class KeyDown(val keyCode: Int) : PendingEvent()
        class KeyUp(val keyCode: Int) : PendingEvent()
    }

    private val pendingEvents = java.util.concurrent.ConcurrentLinkedQueue<PendingEvent>()

    fun postTouchDown(pointerId: Int, x: Float, y: Float) {
        pendingEvents.add(PendingEvent.Down(pointerId, x, y))
    }

    fun postTouchMove(pointerId: Int, x: Float, y: Float) {
        pendingEvents.add(PendingEvent.Move(pointerId, x, y))
    }

    fun postTouchUp(pointerId: Int) {
        pendingEvents.add(PendingEvent.Up(pointerId))
    }

    fun postTouchCancel() {
        pendingEvents.add(PendingEvent.Cancel)
    }

    fun postKeyDown(keyCode: Int) {
        pendingEvents.add(PendingEvent.KeyDown(keyCode))
    }

    fun postKeyUp(keyCode: Int) {
        pendingEvents.add(PendingEvent.KeyUp(keyCode))
    }

    /** Dispatches queued input events (called by the engine on the game thread). */
    fun dispatchPending() {
        while (true) {
            when (val e = pendingEvents.poll() ?: break) {
                is PendingEvent.Down -> onTouchDown(e.id, e.x, e.y)
                is PendingEvent.Move -> onTouchMove(e.id, e.x, e.y)
                is PendingEvent.Up -> onTouchUp(e.id)
                is PendingEvent.Cancel -> onTouchCancel()
                is PendingEvent.KeyDown -> handleKeyDown(e.keyCode)
                is PendingEvent.KeyUp -> handleKeyUp(e.keyCode)
            }
        }
    }

    fun addTouchListener(listener: TouchListener) {
        if (!touchListeners.contains(listener)) touchListeners.add(listener)
    }

    fun removeTouchListener(listener: TouchListener) {
        touchListeners.remove(listener)
    }

    fun onTouchDown(pointerId: Int, x: Float, y: Float) {
        activePointers.add(pointerId)
        // Topmost (last registered) listener gets the event first.
        for (i in touchListeners.indices.reversed()) {
            if (touchListeners[i].onTouchDown(pointerId, x, y)) break
        }
    }

    fun onTouchMove(pointerId: Int, x: Float, y: Float) {
        for (i in touchListeners.indices.reversed()) {
            touchListeners[i].onTouchMove(pointerId, x, y)
        }
    }

    fun onTouchUp(pointerId: Int) {
        activePointers.remove(pointerId)
        for (i in touchListeners.indices.reversed()) {
            touchListeners[i].onTouchUp(pointerId)
        }
    }

    fun onTouchCancel() {
        for (id in HashSet(activePointers)) {
            onTouchUp(id)
        }
        activePointers.clear()
    }
}
