package edu.hitsz.aircraftwar.data.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * SQLiteOpenHelper（对应实验四 RankDbHelper）
 * 数据库文件存储于应用沙箱 databases/rank.db
 */
class RankDbHelper(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DB_NAME,
    null,
    DB_VERSION
) {
    override fun onCreate(db: SQLiteDatabase) {
        val sql = """
            CREATE TABLE $TABLE_RANK (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_NAME TEXT NOT NULL,
                $COL_SCORE INTEGER NOT NULL,
                $COL_DIFFICULTY INTEGER NOT NULL,
                $COL_TIME TEXT NOT NULL
            )
        """.trimIndent()
        db.execSQL(sql)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_RANK")
        onCreate(db)
    }

    companion object {
        const val DB_NAME = "rank.db"
        const val DB_VERSION = 1
        const val TABLE_RANK = "rank"
        const val COL_ID = "_id"
        const val COL_NAME = "name"
        const val COL_SCORE = "score"
        const val COL_DIFFICULTY = "difficulty"
        const val COL_TIME = "time"
    }
}
