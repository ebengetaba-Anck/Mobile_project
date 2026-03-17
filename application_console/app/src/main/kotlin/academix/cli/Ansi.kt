package academix.cli

/** Minimal ANSI helpers — wraps Jansi reset so colors work on all platforms. */
object Ansi {
    const val RESET   = "\u001B[0m"
    const val BOLD    = "\u001B[1m"
    const val CYAN    = "\u001B[36m"
    const val YELLOW  = "\u001B[33m"
    const val GREEN   = "\u001B[32m"
    const val RED     = "\u001B[31m"
    const val MAGENTA = "\u001B[35m"
    const val BLUE    = "\u001B[34m"
    const val WHITE   = "\u001B[97m"
    const val DIM     = "\u001B[2m"

    fun cyan(s: Any)    = "$CYAN$s$RESET"
    fun yellow(s: Any)  = "$YELLOW$s$RESET"
    fun green(s: Any)   = "$GREEN$s$RESET"
    fun red(s: Any)     = "$RED$s$RESET"
    fun magenta(s: Any) = "$MAGENTA$s$RESET"
    fun bold(s: Any)    = "$BOLD$s$RESET"
    fun dim(s: Any)     = "$DIM$s$RESET"
}
