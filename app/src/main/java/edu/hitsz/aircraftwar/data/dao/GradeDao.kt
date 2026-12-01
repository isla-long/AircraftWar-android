package edu.hitsz.aircraftwar.data.dao

import edu.hitsz.aircraftwar.data.model.GradeRecord

/**
 * DAO 模式接口（对应实验四与原项目 GradeDao）
 */
interface GradeDao {
    fun getAllGrades(difficultyFilter: Int? = null): List<GradeRecord>
    fun addGrade(name: String, score: Int, difficulty: Int, time: String): Long
    fun deleteGrade(id: Long)
    fun clearAll()
}
