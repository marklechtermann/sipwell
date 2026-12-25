package com.marklechtermann.sipwell.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.marklechtermann.sipwell.logic.Diary
import com.marklechtermann.sipwell.logic.Entry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

/**
 * The diary in a small SQLite database. All rows are kept in memory as one [Diary]: ten drinks a day are a few thousand
 * rows a year. Writes are single-row statements and are done before the function returns, so nothing gets lost when the
 * app is closed right after a tap.
 */
class DiaryStore(context: Context) {
    private val helper = object : SQLiteOpenHelper(context, "sipwell.db", null, 1) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL("CREATE TABLE entry (id INTEGER PRIMARY KEY AUTOINCREMENT, drink TEXT NOT NULL, ml INTEGER NOT NULL, at INTEGER NOT NULL, day TEXT NOT NULL)")
            db.execSQL("CREATE TABLE goal (day TEXT PRIMARY KEY, ml INTEGER NOT NULL)")
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    }

    private val state = MutableStateFlow(load())
    val diary: StateFlow<Diary> = state.asStateFlow()

    @Synchronized
    fun add(drinkId: String, ml: Int, day: LocalDate, at: Long = System.currentTimeMillis()): Entry {
        val values = ContentValues().apply {
            put("drink", drinkId)
            put("ml", ml)
            put("at", at)
            put("day", day.toString())
        }
        val entry = Entry(helper.writableDatabase.insertOrThrow("entry", null, values), drinkId, ml, at, day)
        state.value = state.value.copy(entries = (state.value.entries + entry).sortedBy { it.at })
        return entry
    }

    @Synchronized
    fun delete(id: Long) {
        helper.writableDatabase.delete("entry", "id = ?", arrayOf(id.toString()))
        state.value = state.value.copy(entries = state.value.entries.filterNot { it.id == id })
    }

    /** Sets the goal from [day] on. */
    @Synchronized
    fun setGoal(day: LocalDate, ml: Int) {
        val values = ContentValues().apply {
            put("day", day.toString())
            put("ml", ml)
        }
        helper.writableDatabase.insertWithOnConflict("goal", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        state.value = state.value.copy(goals = state.value.goals + (day to ml))
    }

    private fun load(): Diary {
        val db = helper.writableDatabase
        val entries = db.rawQuery("SELECT id, drink, ml, at, day FROM entry ORDER BY at, id", null).use { c ->
            buildList {
                while (c.moveToNext()) {
                    // Merged drinks get their current id here, so the statistics see one drink. The rows stay as they are.
                    add(Entry(c.getLong(0), Drink.byId(c.getString(1)).id, c.getInt(2), c.getLong(3), LocalDate.parse(c.getString(4))))
                }
            }
        }
        val goals = db.rawQuery("SELECT day, ml FROM goal", null).use { c ->
            buildMap { while (c.moveToNext()) put(LocalDate.parse(c.getString(0)), c.getInt(1)) }
        }
        return Diary(entries, goals)
    }
}
