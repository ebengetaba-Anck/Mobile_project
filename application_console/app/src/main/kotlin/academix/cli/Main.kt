package academix.cli

import academix.database.DatabaseManager
import academix.export.ExcelExporter
import academix.repository.*
import academix.services.*
import org.fusesource.jansi.AnsiConsole

fun main() {
    AnsiConsole.systemInstall()
    DatabaseManager.init()

    val classRepo   = ClassRepository()
    val studentRepo = StudentRepository()
    val subjectRepo = SubjectRepository()
    val gradeRepo   = GradeRepository()
    val ranking     = RankingService(studentRepo, subjectRepo, gradeRepo, classRepo)
    val exporter    = ExcelExporter(subjectRepo)

    val app = AcademixCLI(classRepo, studentRepo, subjectRepo, gradeRepo, ranking, exporter)
    app.run()

    AnsiConsole.systemUninstall()
}
