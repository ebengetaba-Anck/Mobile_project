package academix.export

import academix.models.StudentResult
import academix.repository.SubjectRepository
import org.apache.poi.ss.usermodel.*
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.FileOutputStream

class ExcelExporter(private val subjectRepo: SubjectRepository) {

    fun export(results: List<StudentResult>, filePath: String) {
        val workbook = XSSFWorkbook()
        val sheet    = workbook.createSheet("Results")

        val subjects = subjectRepo.findAll()

        // ── Styles ────────────────────────────────────────────────────────────
        val headerStyle = workbook.createCellStyle().apply {
            fillForegroundColor = IndexedColors.DARK_BLUE.index
            fillPattern         = FillPatternType.SOLID_FOREGROUND
            alignment           = HorizontalAlignment.CENTER
            val font = workbook.createFont().also {
                it.bold      = true
                it.color     = IndexedColors.WHITE.index
                it.fontHeightInPoints = 11
            }
            setFont(font)
        }
        val altStyle = workbook.createCellStyle().apply {
            fillForegroundColor = IndexedColors.LIGHT_CORNFLOWER_BLUE.index
            fillPattern         = FillPatternType.SOLID_FOREGROUND
        }
        val numStyle = workbook.createCellStyle().apply {
            dataFormat = workbook.createDataFormat().getFormat("0.00")
        }

        // ── Header row ────────────────────────────────────────────────────────
        val headers = mutableListOf("Rank", "Last Name", "First Name", "Class") +
                subjects.map { "${it.name} (×${it.coefficient})" } +
                listOf("Average", "Grade")

        sheet.createRow(0).also { row ->
            headers.forEachIndexed { col, title ->
                row.createCell(col).apply {
                    setCellValue(title)
                    cellStyle = headerStyle
                }
            }
        }

        // ── Data rows ─────────────────────────────────────────────────────────
        results.forEachIndexed { idx, r ->
            val row   = sheet.createRow(idx + 1)
            val style = if (idx % 2 == 1) altStyle else null

            fun cell(col: Int, value: String)  = row.createCell(col).also { it.setCellValue(value);  style?.let { s -> it.cellStyle = s } }
            fun cell(col: Int, value: Double)  = row.createCell(col).also { it.setCellValue(value);  it.cellStyle = numStyle }

            cell(0, r.rank.toString())
            cell(1, r.student.lastName)
            cell(2, r.student.firstName)
            cell(3, r.className)

            subjects.forEachIndexed { sIdx, subject ->
                val score = r.scores[subject.name]
                if (score != null) cell(4 + sIdx, score)
                else row.createCell(4 + sIdx).setCellValue("—")
            }

            cell(4 + subjects.size,     r.average)
            cell(4 + subjects.size + 1, r.grade)
        }

        // ── Auto-size columns ─────────────────────────────────────────────────
        headers.indices.forEach { sheet.autoSizeColumn(it) }

        FileOutputStream(filePath).use { workbook.write(it) }
        workbook.close()
    }
}
