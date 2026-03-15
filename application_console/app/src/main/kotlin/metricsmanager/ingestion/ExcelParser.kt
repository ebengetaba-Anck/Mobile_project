package metricsmanager.ingestion

import metricsmanager.domain.Grade
import metricsmanager.domain.Student
import metricsmanager.domain.Subject
import org.apache.poi.ss.usermodel.WorkbookFactory
import org.apache.poi.ss.usermodel.CellType
import java.io.File

class ExcelParser {
    
    data class ParseResult(
        val students: List<Student>,
        val errors: List<String>
    )
    
    fun loadWorkbook(filePath: String): ParseResult {
        val errors = mutableListOf<String>()
        
        try {
            val file = File(filePath)
            if (!file.exists()) {
                errors.add("Fichier non trouvé: $filePath")
                return ParseResult(emptyList(), errors)
            }
            
            val workbook = WorkbookFactory.create(file)
            val sheet = workbook.getSheetAt(0)
            
            return parseSheet(sheet, errors)
        } catch (e: Exception) {
            errors.add("Erreur lors de la lecture du fichier: ${e.message}")
            return ParseResult(emptyList(), errors)
        }
    }
    
    private fun parseSheet(sheet: org.apache.poi.ss.usermodel.Sheet, errors: MutableList<String>): ParseResult {
        val students = mutableListOf<Student>()
        
        // Première ligne = en-têtes
        val headerRow = sheet.getRow(0) ?: run {
            errors.add("Aucune ligne d'en-tête trouvée")
            return ParseResult(emptyList(), errors)
        }
        
        // Extraire les matières (colonnes après ID et Nom)
        val subjects = extractSubjects(headerRow)
        
        // Parcourir les lignes d'étudiants
        for (rowIndex in 1..sheet.lastRowNum) {
            val row = sheet.getRow(rowIndex) ?: continue
            
            try {
                val studentId = getCellValue(row.getCell(0))
                val studentName = getCellValue(row.getCell(1))
                
                if (studentId.isBlank() || studentName.isBlank()) {
                    errors.add("Ligne $rowIndex: ID ou nom manquant")
                    continue
                }
                
                val grades = mutableListOf<Grade>()
                
                // Extraire les notes pour chaque matière
                subjects.forEachIndexed { index, subject ->
                    val cell = row.getCell(index + 2)
                    val scoreStr = getCellValue(cell)
                    
                    if (scoreStr.isNotBlank()) {
                        try {
                            val score = scoreStr.toDouble()
                            if (score in 0.0..100.0) {
                                grades.add(Grade(subject, score))
                            } else {
                                errors.add("Ligne $rowIndex, ${subject.name}: Note hors limites ($score)")
                            }
                        } catch (e: NumberFormatException) {
                            errors.add("Ligne $rowIndex, ${subject.name}: Format invalide ($scoreStr)")
                        }
                    }
                }
                
                students.add(Student(studentId, studentName, grades))
                
            } catch (e: Exception) {
                errors.add("Ligne $rowIndex: Erreur de parsing - ${e.message}")
            }
        }
        
        return ParseResult(students, errors)
    }
    
    private fun extractSubjects(headerRow: org.apache.poi.ss.usermodel.Row): List<Subject> {
        val subjects = mutableListOf<Subject>()
        
        // Colonnes après ID (0) et Nom (1)
        for (cellIndex in 2..headerRow.lastCellNum) {
            val cell = headerRow.getCell(cellIndex) ?: continue
            val subjectName = getCellValue(cell)
            
            if (subjectName.isNotBlank()) {

                val coefficient = extractCoefficient(subjectName)
                val cleanName = subjectName.replace(Regex("\\s*\\(coef:\\d+\\.?\\d*\\)"), "").trim()
                subjects.add(Subject(cleanName, coefficient))
            }
        }
        
        return subjects
    }
    
    private fun extractCoefficient(subjectName: String): Double {
        val regex = Regex("\\(coef:(\\d+\\.?\\d*)\\)")
        val match = regex.find(subjectName)
        return match?.groupValues?.get(1)?.toDoubleOrNull() ?: 1.0
    }
    
    private fun getCellValue(cell: org.apache.poi.ss.usermodel.Cell?): String {
        if (cell == null) return ""
        
        return when (cell.cellType) {
            CellType.STRING -> cell.stringCellValue
            CellType.NUMERIC -> cell.numericCellValue.toString()
            CellType.BOOLEAN -> cell.booleanCellValue.toString()
            CellType.FORMULA -> {
                try {
                    cell.numericCellValue.toString()
                } catch (e: Exception) {
                    cell.stringCellValue
                }
            }
            else -> ""
        }
    }
}
