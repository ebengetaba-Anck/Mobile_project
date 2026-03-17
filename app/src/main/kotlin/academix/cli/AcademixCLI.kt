package academix.cli

import academix.export.ExcelExporter
import academix.models.*
import academix.repository.*
import academix.services.*

class AcademixCLI(
    private val classRepo   : ClassRepository,
    private val studentRepo : StudentRepository,
    private val subjectRepo : SubjectRepository,
    private val gradeRepo   : GradeRepository,
    private val ranking     : RankingService,
    private val exporter    : ExcelExporter
) {

    fun run() {
        printBanner()
        var running = true
        while (running) {
            printMainMenu()
            when (Prompt.menuChoice(9)) {
                1    -> manageStudents()
                2    -> manageClasses()
                3    -> manageSubjects()
                4    -> enterGrades()
                5    -> viewGrades()
                6    -> showRanking()
                7    -> exportExcel()
                0    -> running = false
                else -> println(Ansi.red("  Invalid choice. Please try again."))
            }
        }
        println()
        println(Ansi.GREEN + Ansi.BOLD + "  ╔════════════════════════════════════════════════╗" + Ansi.RESET)
        println(Ansi.GREEN + Ansi.BOLD + "  ║" + Ansi.RESET + "     👋 Goodbye! See you next time! 👋       " + Ansi.GREEN + Ansi.BOLD + "║" + Ansi.RESET)
        println(Ansi.GREEN + Ansi.BOLD + "  ╚════════════════════════════════════════════════╝" + Ansi.RESET)
        println()
    }

    // ── Banner ────────────────────────────────────────────────────────────────

    private val banners = listOf(
        // Banner 1 - style slash
        listOf(
            "   _____  _________     _____  ________  ___________   _____  ._______  ___",
            "  /  _  \\ \\_   ___ \\   /  _  \\ \\______ \\ \\_   _____/  /     \\ |   \\   \\/  /",
            " /  /_\\  \\/    \\  \\/  /  /_\\  \\ |    |  \\ |    __)_  /  \\ /  \\|   |\\     / ",
            "/    |    \\     \\____/    |    \\     \\____/    |    \\|        \\   |/     \\ ",
            "\\____|__  /\\______  /\\____|__  /_______  /_______  /\\____|__  /___/___/\\  \\",
            "        \\/        \\/         \\/        \\/         \\/          \\_/"
        ),
        // Banner 2 - style simple
        listOf(
            "     _    ____    _    ____  _____ __  __ _____  __",
            "    / \\  / ___|  / \\  |  _ \\| ____|  \\/  |_ _\\ \\/ /",
            "   / _ \\| |     / _ \\ | | | |  _| | |\\/| || | \\  / ",
            "  / ___ \\ |___ / ___ \\| |_| | |___| |  | || | /  \\ ",
            " /_/   \\_\\____/_/   \\_\\____/|_____|_|  |_|___/_/\\_\\"
        )
    )

    private val colors = listOf(
        Ansi.CYAN, Ansi.GREEN, Ansi.MAGENTA, Ansi.YELLOW, Ansi.BLUE
    )

    private fun printBanner() {
        println("\n")
        val banner = banners.random()
        val color  = colors.random()
        banner.forEach { println(color + Ansi.BOLD + it + Ansi.RESET) }
        println()
        println(color + Ansi.BOLD + "              🎓 Academic Management System v1.0 🎓" + Ansi.RESET)
        println()
    }

    // ── Main menu ─────────────────────────────────────────────────────────────

    private fun printMainMenu() {
        println()
        val boxWidth = 48
        val title = "📋 MAIN MENU"
        val titlePadding = (boxWidth - title.length) / 2
        
        println(Ansi.CYAN + Ansi.BOLD + "  ╔" + "═".repeat(boxWidth) + "╗" + Ansi.RESET)
        println(Ansi.CYAN + Ansi.BOLD + "  ║" + Ansi.RESET + " ".repeat(titlePadding) + title + " ".repeat(boxWidth - title.length - titlePadding) + Ansi.CYAN + Ansi.BOLD + "║" + Ansi.RESET)
        println(Ansi.CYAN + Ansi.BOLD + "  ╠" + "═".repeat(boxWidth) + "╣" + Ansi.RESET)
        
        val items = listOf(
            "1" to "👥 Manage Students",
            "2" to "🏫 Manage Classes",
            "3" to "📚 Manage Subjects",
            "4" to "✏️  Enter Grades",
            "5" to "📊 View Grades",
            "6" to "🏆 Show Ranking",
            "7" to "📤 Export to Excel",
            "0" to "🚪 Quit"
        )
        
        items.forEach { (k, v) ->
            val key = if (k == "0") Ansi.red(Ansi.bold(k)) else Ansi.yellow(Ansi.bold(k))
            // Compter les emojis (2 colonnes) vs texte normal (1 colonne)
            val emojiCount = v.count { it.code > 0xFFFF }  // Les emojis sont > 0xFFFF
            val textLength = v.length - emojiCount
            val visualLength = 1 + 2 + (textLength + emojiCount * 2)  // key + space + text (emoji = 2)
            val padding = boxWidth - visualLength - 1
            val line = "  ║ " + key + " " + v + " ".repeat(padding) + "║"
            println(Ansi.CYAN + Ansi.BOLD + line.substring(0, 4) + Ansi.RESET + line.substring(4, line.length - 1) + Ansi.CYAN + Ansi.BOLD + "║" + Ansi.RESET)
        }
        
        println(Ansi.CYAN + Ansi.BOLD + "  ╚" + "═".repeat(boxWidth) + "╝" + Ansi.RESET)
        print(Ansi.YELLOW + "\n  ➤ Your choice: " + Ansi.RESET)
    }

    // ── Students ──────────────────────────────────────────────────────────────

    private fun manageStudents() {
        var back = false
        while (!back) {
            println()
            println(Ansi.MAGENTA + Ansi.BOLD + "  ╔═══════════════════════════════════════╗" + Ansi.RESET)
            println(Ansi.MAGENTA + Ansi.BOLD + "  ║" + Ansi.RESET + "      👥 STUDENT MANAGEMENT          " + Ansi.MAGENTA + Ansi.BOLD + "║" + Ansi.RESET)
            println(Ansi.MAGENTA + Ansi.BOLD + "  ╚═══════════════════════════════════════╝" + Ansi.RESET)
            println()
            println("  ${Ansi.yellow("1")} → 📋 List Students")
            println("  ${Ansi.yellow("2")} → ➕ Add Student")
            println("  ${Ansi.yellow("3")} → ✏️  Edit Student")
            println("  ${Ansi.yellow("4")} → ❌ Delete Student")
            println("  ${Ansi.red("0")} → ⬅️  Back to Main Menu")
            print(Ansi.YELLOW + "\n  ➤ Choice: " + Ansi.RESET)
            
            when (Prompt.menuChoice(4)) {
                1    -> listStudents()
                2    -> addStudent()
                3    -> editStudent()
                4    -> deleteStudent()
                0    -> back = true
                else -> println(Ansi.red("  ✘ Invalid choice."))
            }
        }
    }

    private fun listStudents() {
        val students = studentRepo.findAll()
        val classes  = classRepo.findAll().associateBy { it.id }
        println()
        if (students.isEmpty()) { 
            println(Ansi.yellow("  ⚠️  No students found."))
            return 
        }
        println(Ansi.CYAN + Ansi.BOLD + "  📋 STUDENT LIST" + Ansi.RESET)
        println()
        TablePrinter.print(
            listOf("ID", "Last Name", "First Name", "Class"),
            students.map { listOf(it.id.toString(), it.lastName, it.firstName, classes[it.classId]?.name ?: "?") }
        )
    }

    private fun addStudent() {
        val classes = classRepo.findAll()
        if (classes.isEmpty()) { 
            println(Ansi.red("\n  ✘ No classes available. Add a class first."))
            return 
        }
        println()
        println(Ansi.CYAN + Ansi.BOLD + "  ➕ ADD NEW STUDENT" + Ansi.RESET)
        println(Ansi.dim("  ─────────────────────────────────────────"))
        println(Ansi.dim("  Available classes: ${classes.joinToString { "[${it.id}] ${it.name}" }}"))
        println()
        val firstName = Prompt.readLine("First name")
        val lastName  = Prompt.readLine("Last name")
        val classId   = Prompt.readInt("Class ID") ?: run { println(Ansi.red("  ✘ Invalid ID.")); return }
        if (classes.none { it.id == classId }) { println(Ansi.red("  ✘ Class not found.")); return }
        studentRepo.insert(firstName, lastName, classId)
        println(Ansi.green("\n  ✔ Student added successfully! 🎉"))
    }

    private fun editStudent() {
        listStudents()
        val id = Prompt.readInt("Student ID to edit") ?: return
        val s  = studentRepo.findById(id) ?: run { println(Ansi.red("  Student not found.")); return }
        val classes = classRepo.findAll()
        println(Ansi.dim("  Leave blank to keep current value."))
        println(Ansi.dim("  Available classes: ${classes.joinToString { "[${it.id}] ${it.name}" }}"))
        val firstName = Prompt.readLine("First name [${s.firstName}]").ifBlank { s.firstName }
        val lastName  = Prompt.readLine("Last name [${s.lastName}]").ifBlank { s.lastName }
        val classRaw  = Prompt.readLine("Class ID [${s.classId}]").ifBlank { s.classId.toString() }
        val classId   = classRaw.toIntOrNull() ?: s.classId
        studentRepo.update(id, firstName, lastName, classId)
        println(Ansi.green("  ✔ Student updated."))
    }

    private fun deleteStudent() {
        listStudents()
        val id = Prompt.readInt("Student ID to delete") ?: return
        if (Prompt.confirm("Delete student #$id and all their grades?")) {
            studentRepo.delete(id)
            println(Ansi.green("  ✔ Student deleted."))
        }
    }

    // ── Classes ───────────────────────────────────────────────────────────────

    private fun manageClasses() {
        var back = false
        while (!back) {
            println()
            println(Ansi.CYAN + Ansi.BOLD + "  ╔═══════════════════════════════════════╗" + Ansi.RESET)
            println(Ansi.CYAN + Ansi.BOLD + "  ║" + Ansi.RESET + "      🏫 CLASS MANAGEMENT            " + Ansi.CYAN + Ansi.BOLD + "║" + Ansi.RESET)
            println(Ansi.CYAN + Ansi.BOLD + "  ╚═══════════════════════════════════════╝" + Ansi.RESET)
            println()
            println("  ${Ansi.yellow("1")} → 📋 List Classes")
            println("  ${Ansi.yellow("2")} → ➕ Add Class")
            println("  ${Ansi.yellow("3")} → ✏️  Edit Class")
            println("  ${Ansi.yellow("4")} → ❌ Delete Class")
            println("  ${Ansi.red("0")} → ⬅️  Back to Main Menu")
            print(Ansi.YELLOW + "\n  ➤ Choice: " + Ansi.RESET)
            
            when (Prompt.menuChoice(4)) {
                1    -> listClasses()
                2    -> addClass()
                3    -> editClass()
                4    -> deleteClass()
                0    -> back = true
                else -> println(Ansi.red("  ✘ Invalid choice."))
            }
        }
    }

    private fun listClasses() {
        val classes = classRepo.findAll()
        println()
        if (classes.isEmpty()) { 
            println(Ansi.yellow("  ⚠️  No classes found."))
            return 
        }
        println(Ansi.CYAN + Ansi.BOLD + "  🏫 CLASS LIST" + Ansi.RESET)
        println()
        TablePrinter.print(listOf("ID", "Name"), classes.map { listOf(it.id.toString(), it.name) })
    }

    private fun addClass() {
        println()
        println(Ansi.CYAN + Ansi.BOLD + "  ➕ ADD NEW CLASS" + Ansi.RESET)
        println(Ansi.dim("  ─────────────────────────────────────────"))
        println()
        val name = Prompt.readLine("Class name")
        if (name.isBlank()) { println(Ansi.red("  ✘ Name cannot be empty.")); return }
        classRepo.insert(name)
        println(Ansi.green("\n  ✔ Class added successfully! 🏫"))
    }

    private fun editClass() {
        listClasses()
        val id   = Prompt.readInt("Class ID to edit") ?: return
        val cls  = classRepo.findById(id) ?: run { println(Ansi.red("  Class not found.")); return }
        val name = Prompt.readLine("New name [${cls.name}]").ifBlank { cls.name }
        classRepo.update(id, name)
        println(Ansi.green("  ✔ Class updated."))
    }

    private fun deleteClass() {
        listClasses()
        val id = Prompt.readInt("Class ID to delete") ?: return
        if (Prompt.confirm("Delete class #$id and all related students?")) {
            classRepo.delete(id)
            println(Ansi.green("  ✔ Class deleted."))
        }
    }

    // ── Subjects ──────────────────────────────────────────────────────────────

    private fun manageSubjects() {
        var back = false
        while (!back) {
            println()
            println(Ansi.GREEN + Ansi.BOLD + "  ╔═══════════════════════════════════════╗" + Ansi.RESET)
            println(Ansi.GREEN + Ansi.BOLD + "  ║" + Ansi.RESET + "      📚 SUBJECT MANAGEMENT          " + Ansi.GREEN + Ansi.BOLD + "║" + Ansi.RESET)
            println(Ansi.GREEN + Ansi.BOLD + "  ╚═══════════════════════════════════════╝" + Ansi.RESET)
            println()
            println("  ${Ansi.yellow("1")} → 📋 List Subjects")
            println("  ${Ansi.yellow("2")} → ➕ Add Subject")
            println("  ${Ansi.yellow("3")} → ✏️  Edit Subject")
            println("  ${Ansi.yellow("4")} → ❌ Delete Subject")
            println("  ${Ansi.red("0")} → ⬅️  Back to Main Menu")
            print(Ansi.YELLOW + "\n  ➤ Choice: " + Ansi.RESET)
            
            when (Prompt.menuChoice(4)) {
                1    -> listSubjects()
                2    -> addSubject()
                3    -> editSubject()
                4    -> deleteSubject()
                0    -> back = true
                else -> println(Ansi.red("  ✘ Invalid choice."))
            }
        }
    }

    private fun listSubjects() {
        val subjects = subjectRepo.findAll()
        println()
        if (subjects.isEmpty()) { 
            println(Ansi.yellow("  ⚠️  No subjects found."))
            return 
        }
        println(Ansi.GREEN + Ansi.BOLD + "  📚 SUBJECT LIST" + Ansi.RESET)
        println()
        TablePrinter.print(
            listOf("ID", "Name", "Coefficient"),
            subjects.map { listOf(it.id.toString(), it.name, it.coefficient.toString()) }
        )
    }

    private fun addSubject() {
        println()
        println(Ansi.GREEN + Ansi.BOLD + "  ➕ ADD NEW SUBJECT" + Ansi.RESET)
        println(Ansi.dim("  ─────────────────────────────────────────"))
        println()
        val name  = Prompt.readLine("Subject name")
        val coeff = Prompt.readDouble("Coefficient") ?: run { println(Ansi.red("  ✘ Invalid coefficient.")); return }
        subjectRepo.insert(name, coeff)
        println(Ansi.green("\n  ✔ Subject added successfully! 📚"))
    }

    private fun editSubject() {
        listSubjects()
        val id   = Prompt.readInt("Subject ID to edit") ?: return
        val subj = subjectRepo.findById(id) ?: run { println(Ansi.red("  Subject not found.")); return }
        val name  = Prompt.readLine("Name [${subj.name}]").ifBlank { subj.name }
        val cRaw  = Prompt.readLine("Coefficient [${subj.coefficient}]").ifBlank { subj.coefficient.toString() }
        val coeff = cRaw.toDoubleOrNull() ?: subj.coefficient
        subjectRepo.update(id, name, coeff)
        println(Ansi.green("  ✔ Subject updated."))
    }

    private fun deleteSubject() {
        listSubjects()
        val id = Prompt.readInt("Subject ID to delete") ?: return
        if (Prompt.confirm("Delete subject #$id?")) {
            subjectRepo.delete(id)
            println(Ansi.green("  ✔ Subject deleted."))
        }
    }

    // ── Grades ────────────────────────────────────────────────────────────────

    private fun enterGrades() {
        listStudents()
        val studentId = Prompt.readInt("Student ID") ?: return
        val student   = studentRepo.findById(studentId) ?: run { println(Ansi.red("  ✘ Student not found.")); return }
        val subjects  = subjectRepo.findAll()
        if (subjects.isEmpty()) { println(Ansi.red("  ✘ No subjects available.")); return }

        println()
        println(Ansi.YELLOW + Ansi.BOLD + "  ✏️  ENTERING GRADES" + Ansi.RESET)
        println(Ansi.dim("  ─────────────────────────────────────────"))
        println(Ansi.cyan("  Student: ${student.firstName} ${student.lastName}"))
        println(Ansi.dim("  Enter a score (0–100) for each subject, or leave blank to skip.\n"))

        for (subject in subjects) {
            val raw = Prompt.readLine("${subject.name} (coeff ${subject.coefficient})")
            if (raw.isBlank()) continue
            val score = raw.toDoubleOrNull()
            if (score == null || score < 0 || score > 100) {
                println(Ansi.red("  ✘ Invalid score — skipped."))
                continue
            }
            gradeRepo.upsert(studentId, subject.id, score)
        }
        println(Ansi.green("\n  ✔ Grades saved successfully! 📝"))
    }

    private fun viewGrades() {
        listStudents()
        val studentId = Prompt.readInt("Student ID") ?: return
        val student   = studentRepo.findById(studentId) ?: run { println(Ansi.red("  ✘ Student not found.")); return }
        val grades    = gradeRepo.findByStudent(studentId)
        val subjects  = subjectRepo.findAll().associateBy { it.id }

        println()
        println(Ansi.CYAN + Ansi.BOLD + "  📊 GRADES FOR: ${student.firstName} ${student.lastName}" + Ansi.RESET)
        println()
        if (grades.isEmpty()) { 
            println(Ansi.yellow("  ⚠️  No grades recorded."))
            return 
        }

        TablePrinter.print(
            listOf("Subject", "Coefficient", "Score"),
            grades.map { g ->
                val subj = subjects[g.subjectId]
                listOf(subj?.name ?: "?", subj?.coefficient?.toString() ?: "?", g.score.toString())
            }
        )
    }

    // ── Ranking ───────────────────────────────────────────────────────────────

    private fun showRanking() {
        val results = ranking.computeResults()
        if (results.isEmpty()) { 
            println(Ansi.yellow("\n  ⚠️  No data to rank."))
            return 
        }

        println()
        println(Ansi.YELLOW + Ansi.BOLD + "  ╔════════════════════════════════════════════════╗" + Ansi.RESET)
        println(Ansi.YELLOW + Ansi.BOLD + "  ║" + Ansi.RESET + "          🏆 ACADEMIC RANKING 🏆              " + Ansi.YELLOW + Ansi.BOLD + "║" + Ansi.RESET)
        println(Ansi.YELLOW + Ansi.BOLD + "  ╚════════════════════════════════════════════════╝" + Ansi.RESET)
        println()
        
        TablePrinter.print(
            listOf("Rank", "Last Name", "First Name", "Class", "Average", "Grade"),
            results.map { r ->
                val avg   = "%.2f".format(r.average)
                val grade = colorGrade(r.grade)
                val rankIcon = when(r.rank) {
                    1 -> "🥇"
                    2 -> "🥈"
                    3 -> "🥉"
                    else -> r.rank.toString()
                }
                listOf(rankIcon, r.student.lastName, r.student.firstName, r.className, avg, grade)
            }
        )
        println()
    }

    private fun colorGrade(grade: String): String = when {
        grade.startsWith("A") -> Ansi.green(grade)
        grade.startsWith("B") -> Ansi.cyan(grade)
        grade.startsWith("C") -> Ansi.yellow(grade)
        grade.startsWith("D") -> Ansi.magenta(grade)
        else                  -> Ansi.red(grade)
    }

    // ── Export ────────────────────────────────────────────────────────────────

    private fun exportExcel() {
        val results = ranking.computeResults()
        if (results.isEmpty()) { 
            println(Ansi.yellow("\n  ⚠️  No data to export."))
            return 
        }
        println()
        println(Ansi.GREEN + Ansi.BOLD + "  📤 EXPORT TO EXCEL" + Ansi.RESET)
        println(Ansi.dim("  ─────────────────────────────────────────"))
        println()
        val path = Prompt.readLine("Output file path [academix_results.xlsx]").ifBlank { "academix_results.xlsx" }
        try {
            exporter.export(results, path)
            println(Ansi.green("\n  ✔ Exported successfully! 🎉"))
            println(Ansi.cyan("  📁 File: $path"))
        } catch (e: Exception) {
            println(Ansi.red("\n  ✘ Export failed: ${e.message}"))
        }
    }
}
