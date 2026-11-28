package com.twodzone.engine.script

/**
 * ZScript — a tiny line-based scripting language for game entities.
 *
 * ```
 * var speed 60
 * on ready
 *   anim walk
 * end
 * on update
 *   speed 60
 *   if wall then flip
 *   if player_near 120 then speed 100
 * end
 * on hit
 *   sound hit
 *   free
 * end
 * on timer 2
 *   print 1
 * end
 * ```
 *
 * Statements: `var/set/add NAME expr`, `speed expr`, `vel x y`, `jump expr`,
 * `gravity expr`, `pos x y`, `flip`, `face left|right`, `anim NAME`,
 * `sound NAME`, `print expr`, `wait expr`, `free`, `if COND then STMT`.
 *
 * Events: `ready`, `update`, `hit`, `timer EXPR` (blocks end with `end`).
 * Conditions: `wall`, `floor`, `ceiling`, `edge`, `key_left`, `key_right`,
 * `key_jump`, `key_attack`, `player_near R`, `player_left`, `player_right`,
 * `facing_left`, `facing_right`, `random P`, or `expr OP expr`.
 */

// ---------------------------------------------------------------- expressions

sealed class Expr {
    abstract fun eval(rt: ScriptRuntime): Float

    class Num(val value: Float) : Expr() {
        override fun eval(rt: ScriptRuntime): Float = value
    }

    class Ref(val name: String) : Expr() {
        override fun eval(rt: ScriptRuntime): Float = rt.lookup(name)
    }

    class Unary(val op: Char, val operand: Expr) : Expr() {
        override fun eval(rt: ScriptRuntime): Float {
            val v = operand.eval(rt)
            return if (op == '-') -v else v
        }
    }

    class Binary(val op: Char, val left: Expr, val right: Expr) : Expr() {
        override fun eval(rt: ScriptRuntime): Float {
            val a = left.eval(rt)
            val b = right.eval(rt)
            return when (op) {
                '+' -> a + b
                '-' -> a - b
                '*' -> a * b
                '/' -> if (kotlin.math.abs(b) < 1e-6f) 0f else a / b
                else -> 0f
            }
        }
    }
}

// ---------------------------------------------------------------- conditions

sealed class Cond {
    abstract fun test(rt: ScriptRuntime): Boolean

    class Flag(val name: String) : Cond() {
        override fun test(rt: ScriptRuntime): Boolean = rt.testFlag(name)
    }

    class Compare(val op: String, val left: Expr, val right: Expr) : Cond() {
        override fun test(rt: ScriptRuntime): Boolean {
            val a = left.eval(rt)
            val b = right.eval(rt)
            return when (op) {
                ">" -> a > b
                "<" -> a < b
                ">=" -> a >= b
                "<=" -> a <= b
                "==" -> kotlin.math.abs(a - b) < 1e-4f
                "!=" -> kotlin.math.abs(a - b) >= 1e-4f
                else -> false
            }
        }
    }

    class Near(val radius: Expr) : Cond() {
        override fun test(rt: ScriptRuntime): Boolean = rt.testNear(radius.eval(rt))
    }

    class Chance(val percent: Expr) : Cond() {
        override fun test(rt: ScriptRuntime): Boolean =
            Math.random().toFloat() * 100f < percent.eval(rt)
    }
}

// ---------------------------------------------------------------- statements

sealed class Stmt {
    /** Returns false when the statement blocked (a `wait`); the handler sleeps. */
    abstract fun exec(rt: ScriptRuntime): Boolean

    class Set(val name: String, val expr: Expr) : Stmt() {
        override fun exec(rt: ScriptRuntime): Boolean {
            rt.vars[name] = expr.eval(rt)
            return true
        }
    }

    class Add(val name: String, val expr: Expr) : Stmt() {
        override fun exec(rt: ScriptRuntime): Boolean {
            rt.vars[name] = (rt.vars[name] ?: 0f) + expr.eval(rt)
            return true
        }
    }

    class Speed(val expr: Expr) : Stmt() {
        override fun exec(rt: ScriptRuntime): Boolean {
            rt.host.vx = expr.eval(rt)
            return true
        }
    }

    class Vel(val x: Expr, val y: Expr) : Stmt() {
        override fun exec(rt: ScriptRuntime): Boolean {
            rt.host.vx = x.eval(rt)
            rt.host.vy = y.eval(rt)
            return true
        }
    }

    class Jump(val expr: Expr) : Stmt() {
        override fun exec(rt: ScriptRuntime): Boolean {
            if (rt.host.onFloor) rt.host.vy = -expr.eval(rt)
            return true
        }
    }

    class Gravity(val expr: Expr) : Stmt() {
        override fun exec(rt: ScriptRuntime): Boolean {
            rt.host.gravityScale = expr.eval(rt)
            return true
        }
    }

    class Pos(val x: Expr, val y: Expr) : Stmt() {
        override fun exec(rt: ScriptRuntime): Boolean {
            rt.host.x = x.eval(rt)
            rt.host.y = y.eval(rt)
            return true
        }
    }

    class Flip : Stmt() {
        override fun exec(rt: ScriptRuntime): Boolean {
            rt.host.setFacing(!rt.host.facingRight)
            return true
        }
    }

    class Face(val right: Boolean) : Stmt() {
        override fun exec(rt: ScriptRuntime): Boolean {
            rt.host.setFacing(right)
            return true
        }
    }

    class Anim(val name: String) : Stmt() {
        override fun exec(rt: ScriptRuntime): Boolean {
            rt.host.playAnim(name)
            return true
        }
    }

    class Sound(val name: String) : Stmt() {
        override fun exec(rt: ScriptRuntime): Boolean {
            rt.host.playSound(name)
            return true
        }
    }

    class Print(val expr: Expr) : Stmt() {
        override fun exec(rt: ScriptRuntime): Boolean {
            val v = expr.eval(rt)
            val i = v.toInt()
            rt.host.print(if (kotlin.math.abs(v - i) < 1e-3f) i.toString() else v.toString())
            return true
        }
    }

    class Wait(val expr: Expr) : Stmt() {
        override fun exec(rt: ScriptRuntime): Boolean {
            rt.sleepSeconds = expr.eval(rt).coerceAtLeast(0f)
            return false
        }
    }

    class Free : Stmt() {
        override fun exec(rt: ScriptRuntime): Boolean {
            rt.host.destroy()
            return true
        }
    }

    class If(val cond: Cond, val then: Stmt) : Stmt() {
        override fun exec(rt: ScriptRuntime): Boolean {
            return if (cond.test(rt)) then.exec(rt) else true
        }
    }
}

// ------------------------------------------------------------------- program

class ScriptHandler(val event: String, val arg: Float, val body: List<Stmt>)

class ScriptProgram(
    val handlers: List<ScriptHandler>,
    val initialVars: Map<String, Float>
)

/**
 * Line-based parser for ZScript. Throws [ScriptError] with a line number on
 * invalid input.
 */
object ScriptParser {

    class Error(line: Int, message: String) : RuntimeException("ZScript line $line: $message")

    private val RELATIONS = setOf(">", "<", ">=", "<=", "==", "!=")
    private val OPERATOR_TOKENS = setOf("+", "-", "*", "/", "(", ")")

    fun parse(source: String): ScriptProgram {
        val handlers = ArrayList<ScriptHandler>()
        val vars = LinkedHashMap<String, Float>()

        var event = ""
        var eventArg = 0f
        var body: MutableList<Stmt>? = null
        var lineNo = 0

        for (raw in source.split('\n')) {
            lineNo++
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) continue

            val tokens = tokenize(line, lineNo)
            if (tokens.isEmpty()) continue

            when {
                tokens[0] == "on" -> {
                    if (body != null) throw Error(lineNo, "missing 'end' before 'on'")
                    event = tokens.getOrElse(1) { "" }
                    eventArg = if (tokens.size > 2) {
                        literal(parseExprAt(tokens, 2, lineNo).first, lineNo)
                    } else 0f
                    body = ArrayList()
                }
                tokens[0] == "end" -> {
                    val b = body ?: throw Error(lineNo, "'end' without 'on'")
                    handlers.add(ScriptHandler(event, eventArg, b))
                    body = null
                }
                tokens[0] == "var" && body == null -> {
                    if (tokens.size < 3) throw Error(lineNo, "var needs a name and value")
                    vars[tokens[1]] = literal(parseExprAt(tokens, 2, lineNo).first, lineNo)
                }
                else -> {
                    val b = body ?: throw Error(lineNo, "statement outside of an 'on' block")
                    b.add(parseStmt(tokens, lineNo))
                }
            }
        }
        if (body != null) throw Error(lineNo, "missing 'end'")
        return ScriptProgram(handlers, vars)
    }

    /** Evaluates a constant expression (var initializers, timer args). */
    private fun literal(e: Expr, lineNo: Int): Float = when (e) {
        is Expr.Num -> e.value
        is Expr.Unary -> if (e.op == '-') -literal(e.operand, lineNo) else literal(e.operand, lineNo)
        else -> throw Error(lineNo, "expected a constant number")
    }

    // ------------------------------------------------------------- tokenizer

    internal fun tokenize(line: String, lineNo: Int): List<String> {
        val out = ArrayList<String>()
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == ' ' || c == '\t' || c == '\r' -> i++
                c == '#' -> break
                c.isDigit() || (c == '-' && numberFollows(out)) -> {
                    val start = i
                    if (c == '-') i++
                    while (i < line.length && (line[i].isDigit() || line[i] == '.')) i++
                    out.add(line.substring(start, i))
                }
                c.isLetter() || c == '_' -> {
                    val start = i
                    while (i < line.length && (line[i].isLetterOrDigit() || line[i] == '_' || line[i] == '.')) i++
                    out.add(line.substring(start, i))
                }
                c == '=' && i + 1 < line.length && line[i + 1] == '=' -> {
                    out.add("=="); i += 2
                }
                c == '!' && i + 1 < line.length && line[i + 1] == '=' -> {
                    out.add("!="); i += 2
                }
                c == '>' || c == '<' -> {
                    if (i + 1 < line.length && line[i + 1] == '=') {
                        out.add("$c="); i += 2
                    } else {
                        out.add(c.toString()); i++
                    }
                }
                c == '+' || c == '-' || c == '*' || c == '/' || c == '(' || c == ')' -> {
                    out.add(c.toString()); i++
                }
                else -> throw Error(lineNo, "unexpected character '$c'")
            }
        }
        return out
    }

    /** A '-' begins a negative number after an operator/open-paren/at start. */
    private fun numberFollows(out: List<String>): Boolean =
        out.isEmpty() || out.last() in OPERATOR_TOKENS || out.last() in RELATIONS

    // ------------------------------------------------------------ statements

    private fun parseStmt(tokens: List<String>, lineNo: Int): Stmt {
        return when (tokens[0]) {
            "var" -> {
                requireSize(tokens, 3, lineNo, "var needs a name and value")
                Stmt.Set(tokens[1], parseExprAt(tokens, 2, lineNo).first)
            }
            "set" -> {
                requireSize(tokens, 3, lineNo, "set needs a name and value")
                Stmt.Set(tokens[1], parseExprAt(tokens, 2, lineNo).first)
            }
            "add" -> {
                requireSize(tokens, 3, lineNo, "add needs a name and value")
                Stmt.Add(tokens[1], parseExprAt(tokens, 2, lineNo).first)
            }
            "speed" -> Stmt.Speed(parseExprAt(tokens, 1, lineNo).first)
            "vel" -> {
                val (ex, next) = parseProductAt(tokens, 1, lineNo)
                val (ey, end) = parseExprAt(tokens, next, lineNo)
                requireEnd(tokens, end, lineNo)
                Stmt.Vel(ex, ey)
            }
            "jump" -> Stmt.Jump(parseExprAt(tokens, 1, lineNo).first)
            "gravity" -> Stmt.Gravity(parseExprAt(tokens, 1, lineNo).first)
            "pos" -> {
                val (ex, next) = parseProductAt(tokens, 1, lineNo)
                val (ey, end) = parseExprAt(tokens, next, lineNo)
                requireEnd(tokens, end, lineNo)
                Stmt.Pos(ex, ey)
            }
            "flip" -> Stmt.Flip()
            "face" -> {
                requireSize(tokens, 2, lineNo, "face needs left or right")
                when (tokens[1]) {
                    "left" -> Stmt.Face(false)
                    "right" -> Stmt.Face(true)
                    else -> throw Error(lineNo, "face expects left or right")
                }
            }
            "anim" -> {
                requireSize(tokens, 2, lineNo, "anim needs a name")
                Stmt.Anim(tokens[1])
            }
            "sound" -> {
                requireSize(tokens, 2, lineNo, "sound needs a name")
                Stmt.Sound(tokens[1])
            }
            "print" -> Stmt.Print(parseExprAt(tokens, 1, lineNo).first)
            "wait" -> Stmt.Wait(parseExprAt(tokens, 1, lineNo).first)
            "free" -> Stmt.Free()
            "if" -> parseIf(tokens, lineNo)
            else -> throw Error(lineNo, "unknown statement '${tokens[0]}'")
        }
    }

    private fun parseIf(tokens: List<String>, lineNo: Int): Stmt {
        val thenIndex = tokens.indexOf("then")
        if (thenIndex <= 1 || thenIndex == tokens.size - 1) {
            throw Error(lineNo, "if needs: if COND then STMT")
        }
        val cond = parseCond(tokens.subList(1, thenIndex), lineNo)
        val then = parseStmt(tokens.subList(thenIndex + 1, tokens.size), lineNo)
        return Stmt.If(cond, then)
    }

    private fun parseCond(tokens: List<String>, lineNo: Int): Cond {
        if (tokens.isEmpty()) throw Error(lineNo, "empty condition")
        if (tokens[0] == "player_near" && tokens.size > 1) {
            return Cond.Near(parseExprAt(tokens, 1, lineNo).first)
        }
        if (tokens[0] == "random" && tokens.size > 1) {
            return Cond.Chance(parseExprAt(tokens, 1, lineNo).first)
        }
        val relIndex = tokens.indexOfFirst { it in RELATIONS }
        return if (relIndex > 0 && relIndex < tokens.size - 1) {
            Cond.Compare(
                tokens[relIndex],
                parseExprAt(tokens.subList(0, relIndex), 0, lineNo).first,
                parseExprAt(tokens.subList(relIndex + 1, tokens.size), 0, lineNo).first
            )
        } else {
            if (tokens.size != 1) throw Error(lineNo, "bad condition '${tokens.joinToString(" ")}'")
            Cond.Flag(tokens[0])
        }
    }

    // ------------------------------------------------------------ expressions

    private fun parseExprAt(tokens: List<String>, from: Int, lineNo: Int): Pair<Expr, Int> {
        val cursor = ExprCursor(tokens, lineNo, from)
        val e = cursor.parseSum()
        return e to cursor.i
    }

    /**
     * First argument of two-arg statements (`vel x y`, `pos x y`) parses at
     * product level so a leading '-' of the second argument stays unary
     * (`vel 40 -120` is x=40, y=-120). Wrap sums in parentheses.
     */
    private fun parseProductAt(tokens: List<String>, from: Int, lineNo: Int): Pair<Expr, Int> {
        val cursor = ExprCursor(tokens, lineNo, from)
        val e = cursor.parseProduct()
        return e to cursor.i
    }

    private fun requireEnd(tokens: List<String>, end: Int, lineNo: Int) {
        if (end < tokens.size) throw Error(lineNo, "unexpected '${tokens[end]}'")
    }

    private class ExprCursor(val tokens: List<String>, val lineNo: Int, start: Int) {
        var i = start
        fun atEnd() = i >= tokens.size
        fun peek(): String = if (atEnd()) "" else tokens[i]
        fun next(): String = tokens[i++]

        fun parseSum(): Expr {
            var left = parseProduct()
            while (!atEnd() && (peek() == "+" || peek() == "-")) {
                val op = next()[0]
                left = Expr.Binary(op, left, parseProduct())
            }
            return left
        }

        fun parseProduct(): Expr {
            var left = parseUnary()
            while (!atEnd() && (peek() == "*" || peek() == "/")) {
                val op = next()[0]
                left = Expr.Binary(op, left, parseUnary())
            }
            return left
        }

        fun parseUnary(): Expr {
            if (!atEnd() && peek() == "-") {
                next()
                return Expr.Unary('-', parseUnary())
            }
            return parseAtom()
        }

        fun parseAtom(): Expr {
            if (atEnd()) throw Error(lineNo, "unexpected end of expression")
            val t = next()
            return when {
                t == "(" -> {
                    val e = parseSum()
                    if (atEnd() || next() != ")") throw Error(lineNo, "missing ')'")
                    e
                }
                t.firstOrNull()?.isDigit() == true ->
                    Expr.Num(t.toFloatOrNull() ?: throw Error(lineNo, "bad number '$t'"))
                t == "-" -> Expr.Unary('-', parseAtom())
                t.firstOrNull()?.isLetter() == true || t.first() == '_' -> Expr.Ref(t)
                else -> throw Error(lineNo, "unexpected '$t' in expression")
            }
        }
    }

    private fun requireSize(tokens: List<String>, min: Int, lineNo: Int, message: String) {
        if (tokens.size < min) throw Error(lineNo, message)
    }
}
