package academix.repository

import academix.database.Classes
import academix.models.AcademicClass
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.transactions.transaction

class ClassRepository {

    fun findAll(): List<AcademicClass> = transaction {
        Classes.selectAll().map { it.toClass() }
    }

    fun findById(id: Int): AcademicClass? = transaction {
        Classes.selectAll().where { Classes.id eq id }.singleOrNull()?.toClass()
    }

    fun findByName(name: String): AcademicClass? = transaction {
        Classes.selectAll().where { Classes.name eq name }.singleOrNull()?.toClass()
    }

    fun insert(name: String): AcademicClass = transaction {
        val id = Classes.insert { it[Classes.name] = name } get Classes.id
        AcademicClass(id, name)
    }

    fun update(id: Int, name: String): Boolean = transaction {
        Classes.update({ Classes.id eq id }) { it[Classes.name] = name } > 0
    }

    fun delete(id: Int): Boolean = transaction {
        Classes.deleteWhere { Classes.id eq id } > 0
    }

    private fun ResultRow.toClass() = AcademicClass(this[Classes.id], this[Classes.name])
}
