package metricsmanager.cli

import metricsmanager.analytics.AverageCalculator
import metricsmanager.analytics.AnalyticsEngine
import metricsmanager.ingestion.ExcelParser
import metricsmanager.ranking.GradeMapper
import metricsmanager.ranking.RankingEngine
import metricsmanager.reporting.ConsoleReporter

fun main(args: Array<String>) {
    val cli = MetricsManagerCLI()
    cli.run(args)
}

class MetricsManagerCLI {

    private val parser = ExcelParser()
    private val calculator = AverageCalculator()
    private val gradeMapper = GradeMapper()
    private val rankingEngine = RankingEngine(gradeMapper)
    private val analyticsEngine = AnalyticsEngine(calculator, rankingEngine)
    private val reporter = ConsoleReporter(gradeMapper)

    fun run(args: Array<String>) {
        if (args.isEmpty()) {
            printUsage()
            return
        }

        val command = args[0]
        val filePath = args.getOrNull(1)

        if (filePath == null) {
            println("❌ Erreur: Fichier Excel requis")
            printUsage()
            return
        }

        when (command) {
            "analyze" -> analyzeCommand(filePath)
            "rank" -> rankCommand(filePath)
            "stats" -> statsCommand(filePath)
            "report" -> reportCommand(filePath)
            else -> {
                println("❌ Commande inconnue: $command")
                printUsage()
            }
        }
    }

    private fun analyzeCommand(filePath: String) {
        println("📊 Analyse du fichier: $filePath\n")

        val parseResult = parser.loadWorkbook(filePath)

        if (parseResult.errors.isNotEmpty()) {
            println("⚠️  Erreurs détectées:")
            parseResult.errors.forEach { println("  - $it") }
            println()
        }

        if (parseResult.students.isEmpty()) {
            println("❌ Aucun étudiant trouvé")
            return
        }

        val record = analyticsEngine.processStudents(parseResult.students)
        reporter.printAnalysis(record)
    }

    private fun rankCommand(filePath: String) {
        println("🏆 Classement des étudiants\n")

        val parseResult = parser.loadWorkbook(filePath)

        if (parseResult.students.isEmpty()) {
            println("❌ Aucun étudiant trouvé")
            return
        }

        val record = analyticsEngine.processStudents(parseResult.students)
        reporter.printRanking(record.students)
    }

    private fun statsCommand(filePath: String) {
        println("📈 Statistiques académiques\n")

        val parseResult = parser.loadWorkbook(filePath)

        if (parseResult.students.isEmpty()) {
            println("❌ Aucun étudiant trouvé")
            return
        }

        val record = analyticsEngine.processStudents(parseResult.students)
        reporter.printStatistics(record.statistics)
    }

    private fun reportCommand(filePath: String) {
        println("📋 Rapport complet\n")

        val parseResult = parser.loadWorkbook(filePath)

        if (parseResult.errors.isNotEmpty()) {
            println("⚠️  Erreurs:")
            parseResult.errors.forEach { println("  - $it") }
            println()
        }

        if (parseResult.students.isEmpty()) {
            println("❌ Aucun étudiant trouvé")
            return
        }

        val record = analyticsEngine.processStudents(parseResult.students)
        reporter.printFullReport(record)
    }

    private fun printUsage() {
        println("""
            ╔═══════════════════════════════════════╗
            ║      METRICS MANAGER v1.0.0          ║
            ╚═══════════════════════════════════════╝

            Usage: metrics-manager <command> <file.xlsx>

            Commandes:
              analyze <file>  - Analyse complète des notes
              rank <file>     - Affiche le classement
              stats <file>    - Affiche les statistiques
              report <file>   - Rapport complet

            Exemple:
              metrics-manager analyze notes.xlsx
        """.trimIndent())
    }
}
