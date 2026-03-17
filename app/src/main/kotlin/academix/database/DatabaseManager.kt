package academix.database

import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.transactions.transaction

// ── Table definitions ────────────────────────────────────────────────────────

object Classes : Table("classes") {
    val id   = integer("id").autoIncrement()
    val name = varchar("name", 100).uniqueIndex()
    override val primaryKey = PrimaryKey(id)
}

object Students : Table("students") {
    val id        = integer("id").autoIncrement()
    val firstName = varchar("first_name", 100)
    val lastName  = varchar("last_name", 100)
    val classId   = integer("class_id").references(Classes.id, onDelete = ReferenceOption.CASCADE)
    override val primaryKey = PrimaryKey(id)
}

object Subjects : Table("subjects") {
    val id          = integer("id").autoIncrement()
    val name        = varchar("name", 100).uniqueIndex()
    val coefficient = double("coefficient")
    override val primaryKey = PrimaryKey(id)
}

object Grades : Table("grades") {
    val id        = integer("id").autoIncrement()
    val studentId = integer("student_id").references(Students.id, onDelete = ReferenceOption.CASCADE)
    val subjectId = integer("subject_id").references(Subjects.id, onDelete = ReferenceOption.CASCADE)
    val score     = double("score")
    override val primaryKey = PrimaryKey(id)
    init { uniqueIndex(studentId, subjectId) }
}

// ── Manager ──────────────────────────────────────────────────────────────────

object DatabaseManager {

    fun init(path: String = "academix.db") {
        Database.connect("jdbc:sqlite:$path", driver = "org.sqlite.JDBC")
        transaction {
            connection.prepareStatement("PRAGMA foreign_keys = ON", false).executeUpdate()
            SchemaUtils.createMissingTablesAndColumns(Classes, Students, Subjects, Grades)
        }
    }
}
