package academix.cli

/** Renders a dynamic ASCII table with ANSI-coloured headers. */
object TablePrinter {

    fun print(headers: List<String>, rows: List<List<String>>) {
        // Calculer les largeurs en ignorant les codes ANSI
        val allRows  = listOf(headers) + rows
        val widths   = headers.indices.map { col -> 
            allRows.maxOf { row -> 
                stripAnsi(row.getOrElse(col) { "" }).length 
            }
        }
        val sep      = "  +" + widths.joinToString("+") { "-".repeat(it + 2) } + "+"

        println(Ansi.dim(sep))
        printRow(headers, widths, header = true)
        println(Ansi.dim(sep))
        rows.forEachIndexed { idx, row ->
            printRow(row, widths, alt = idx % 2 == 1)
        }
        println(Ansi.dim(sep))
    }

    private fun printRow(cells: List<String>, widths: List<Int>, header: Boolean = false, alt: Boolean = false) {
        val formatted = cells.mapIndexed { i, cell ->
            val stripped = stripAnsi(cell)
            val padding = widths[i] - stripped.length
            val padded = cell + " ".repeat(padding)
            
            when {
                header -> Ansi.bold(Ansi.cyan(padded))
                alt    -> Ansi.dim(padded)
                else   -> padded
            }
        }.joinToString(" | ", prefix = "  | ", postfix = " |")
        println(formatted)
    }
    
    private fun stripAnsi(text: String): String {
        return text.replace(Regex("\u001B\\[[;\\d]*m"), "")
    }
}
