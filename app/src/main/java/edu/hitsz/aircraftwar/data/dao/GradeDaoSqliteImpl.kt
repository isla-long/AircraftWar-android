package edu.hitsz.aircraftwar.data.dao

import android.content.ContentValues
import edu.hitsz.aircraftwar.data.db.RankDbHelper
import edu.hitsz.aircraftwar.data.model.GradeRecord

/**
 * GradeDao 的 SQLite 实现类（对应实验四）
 */
class GradeDaoSqliteImpl(private val dbHelper: RankDbHelper) : GradeDao {

    override fun getAllGrades(difficultyFilter: Int?): List<GradeRecord> {
        val db = dbHelper.readableDatabase
        val selection = if (difficultyFilter != null) "${RankDbHelper.COL_DIFFICULTY} = ?" else null
        val selectionArgs = if (difficultyFilter != null) arrayOf(difficultyFilter.toString()) else null

        val result = mutableListOf<GradeRecord>()
        db.query(
            RankDbHelper.TABLE_RANK,
            arrayOf(
                RankDbHelper.COL_ID,
                RankDbHelper.COL_NAME,
                RankDbHelper.COL_SCORE,
                RankDbHelper.COL_DIFFICULTY,
                RankDbHelper.COL_TIME
            ),
            selection,
            selectionArgs,
            null,
            null,
            "${RankDbHelper.COL_SCORE} DESC"
        ).use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(RankDbHelper.COL_ID)
            val nameIdx = cursor.getColumnIndexOrThrow(RankDbHelper.COL_NAME)
            val scoreIdx = cursor.getColumnIndexOrThrow(RankDbHelper.COL_SCORE)
            val diffIdx = cursor.getColumnIndexOrThrow(RankDbHelper.COL_DIFFICULTY)
            val timeIdx = cursor.getColumnIndexOrThrow(RankDbHelper.COL_TIME)

            while (cursor.moveToNext()) {
                result.add(
                    GradeRecord(
                        id = cursor.getLong(idIdx),
                        name = cursor.getString(nameIdx),
                        score = cursor.getInt(scoreIdx),
                        difficulty = cursor.getInt(diffIdx),
                        time = cursor.getString(timeIdx)
                    )
                )
            }
        }
        return result
    }

    override fun addGrade(name: String, score: Int, difficulty: Int, time: String): Long {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(RankDbHelper.COL_NAME, name.ifBlank { "Player" })
            put(RankDbHelper.COL_SCORE, score)
            put(RankDbHelper.COL_DIFFICULTY, difficulty)
            put(RankDbHelper.COL_TIME, time)
        }
        return db.insert(RankDbHelper.TABLE_RANK, null, values)
    }

    override fun deleteGrade(id: Long) {
        val db = dbHelper.writableDatabase
        db.delete(
            RankDbHelper.TABLE_RANK,
            "${RankDbHelper.COL_ID} = ?",
            arrayOf(id.toString())
        )
    }

    override fun clearAll() {
        val db = dbHelper.writableDatabase
        db.delete(RankDbHelper.TABLE_RANK, null, null)
    }
}
