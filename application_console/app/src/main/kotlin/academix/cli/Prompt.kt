package academix.cli

import kotlin.system.exitProcess

/** Utility functions for reading user input from stdin. */
object Prompt {

    fun readLine(label: String): String {
        print("${Ansi.CYAN}  ➤ $label: ${Ansi.RESET}")
        return readlnOrNull()?.trim() ?: ""
    }

    fun readInt(label: String): Int? {
        val raw = readLine(label)
        return raw.toIntOrNull()
    }

    fun readDouble(label: String): Double? {
        val raw = readLine(label)
        return raw.toDoubleOrNull()
    }

    fun confirm(message: String): Boolean {
        print("${Ansi.YELLOW}  ⚠ $message [y/N]: ${Ansi.RESET}")
        return readlnOrNull()?.trim()?.lowercase() == "y"
    }

    fun pause() {
        print(Ansi.dim("  Press ENTER to continue..."))
        readlnOrNull()
    }

    fun menuChoice(max: Int): Int {
        val choice = readInt("Choice")
        return if (choice != null && choice in 0..max) choice else -1
    }
}
