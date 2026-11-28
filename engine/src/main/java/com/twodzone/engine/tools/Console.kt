package com.twodzone.engine.tools

/**
 * A command console backend: registers named commands, executes lines and
 * keeps an output history. Rendered by [DevConsole]; usable headlessly too.
 *
 * ```
 * console.register("god", "Toggle invulnerability") { args -> god = !god; "god=$god" }
 * console.execute("god")
 * ```
 */
class Console {

    class Command(
        val name: String,
        val help: String,
        val run: (args: List<String>) -> String?
    )

    val commands = LinkedHashMap<String, Command>()

    /** Output history (newest last). */
    val output = ArrayList<String>()

    /** The line currently being typed. */
    var inputBuffer: String = ""

    /** Commands shown as quick-tap chips by [DevConsole]. */
    val quickCommands = ArrayList<String>()

    val maxOutputLines = 100

    fun register(name: String, help: String, run: (args: List<String>) -> String?): Console {
        commands[name.lowercase()] = Command(name.lowercase(), help, run)
        return this
    }

    /** Executes a command line, logging input and output. */
    fun execute(line: String): String? {
        val trimmed = line.trim()
        if (trimmed.isEmpty()) return null
        log("> $trimmed")

        val parts = trimmed.split(Regex("\\s+"))
        val name = parts[0].lowercase()
        val args = if (parts.size > 1) parts.subList(1, parts.size) else emptyList()

        val command = commands[name]
        if (command == null) {
            return log("? unknown command '$name' — try 'help'")
        }
        val result = try {
            command.run(args)
        } catch (e: Exception) {
            "error: ${e.message}"
        }
        if (result != null) log(result)
        return result
    }

    fun log(line: String): String {
        output.add(line)
        while (output.size > maxOutputLines) {
            output.removeAt(0)
        }
        return line
    }

    fun clear() {
        output.clear()
    }

    fun helpText(): String =
        commands.values.joinToString("  ") { it.name }
}
