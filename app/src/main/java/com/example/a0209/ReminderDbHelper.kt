package com.example.a0209

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Reminder(
    val id: Int,
    val taskName: String,
    val remindTime: String,
    val lastTriggeredDate: String?,
    val isEnabled: Int
)

class ReminderDbHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        const val DATABASE_VERSION = 2
        const val DATABASE_NAME = "care_system.db"
        const val TABLE_NAME = "reminders"
        const val COLUMN_ID = "id"
        const val COLUMN_TASK_NAME = "task_name"
        const val COLUMN_REMIND_TIME = "remind_time"
        const val COLUMN_LAST_TRIGGERED_DATE = "last_triggered_date"
        const val COLUMN_IS_ENABLED = "is_enabled"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createTable = """
            CREATE TABLE IF NOT EXISTS $TABLE_NAME (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_TASK_NAME TEXT NOT NULL,
                $COLUMN_REMIND_TIME TEXT NOT NULL,
                $COLUMN_LAST_TRIGGERED_DATE TEXT,
                $COLUMN_IS_ENABLED INTEGER DEFAULT 1
            )
        """
        db.execSQL(createTable)

        val createPolicyTable = """
            CREATE TABLE IF NOT EXISTS sensor_policies (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                sensor_type TEXT NOT NULL,
                trigger_status TEXT NOT NULL,
                system_prompt TEXT,
                user_template TEXT,
                cooldown_minutes INTEGER DEFAULT 10,
                last_triggered_at INTEGER DEFAULT 0
            )
        """
        db.execSQL(createPolicyTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_NAME")
        db.execSQL("DROP TABLE IF EXISTS sensor_policies")
        onCreate(db)
    }

    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        onUpgrade(db, oldVersion, newVersion)
    }

    fun initDemoPolicies() {
        val db = this.writableDatabase
        val cursor = db.rawQuery("SELECT COUNT(*) FROM sensor_policies", null)
        cursor.moveToFirst()
        if (cursor.getInt(0) == 0) {
            val pir = ContentValues().apply {
                put("sensor_type", "PIR")
                put("trigger_status", "active")
                put("system_prompt", "你是一个温暖的护工。")
                put("user_template", "老人在{location}出现了，请说一句简短的问候。")
                put("cooldown_minutes", 1)
            }
            db.insert("sensor_policies", null, pir)

            val fall = ContentValues().apply {
                put("sensor_type", "FALL")
                put("trigger_status", "detected")
                put("system_prompt", "你是一个紧急医疗助手，语气关切且迅速。")
                put("user_template", "检测到老人可能跌倒了！请立即询问情况并确认是否需要帮助。")
                put("cooldown_minutes", 0)
            }
            db.insert("sensor_policies", null, fall)
        }
        cursor.close()
    }

    fun handleSensorTrigger(sensorType: String, status: String, location: String): String? {
        val db = this.readableDatabase
        val now = (System.currentTimeMillis() / 1000).toInt()
        
        val cursor = db.query("sensor_policies", null, "sensor_type = ? AND trigger_status = ?", arrayOf(sensorType, status), null, null, null)
        
        if (cursor.moveToFirst()) {
            val id = cursor.getInt(cursor.getColumnIndexOrThrow("id"))
            val userTemplate = cursor.getString(cursor.getColumnIndexOrThrow("user_template"))
            val cooldown = cursor.getInt(cursor.getColumnIndexOrThrow("cooldown_minutes"))
            val lastTrigger = cursor.getInt(cursor.getColumnIndexOrThrow("last_triggered_at"))

            if (now - lastTrigger < (cooldown * 60)) {
                cursor.close()
                return "COOLING"
            }

            val aiInput = userTemplate.replace("{location}", location)
            
            val values = ContentValues().apply { put("last_triggered_at", now) }
            this.writableDatabase.update("sensor_policies", values, "id = ?", arrayOf(id.toString()))
            
            cursor.close()
            return aiInput
        }
        cursor.close()
        return null
    }

    fun addTask(taskName: String, remindTime: String) {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_TASK_NAME, taskName)
            put(COLUMN_REMIND_TIME, remindTime)
        }
        db.insert(TABLE_NAME, null, values)
        db.close()
    }

    fun checkReminders(): List<Reminder> {
        val db = this.readableDatabase
        val now = Date()
        val currentTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(now)

        val selection = "$COLUMN_REMIND_TIME = ? AND ($COLUMN_LAST_TRIGGERED_DATE IS NULL OR $COLUMN_LAST_TRIGGERED_DATE != ?) AND $COLUMN_IS_ENABLED = 1"
        val selectionArgs = arrayOf(currentTime, todayStr)

        val cursor = db.query(
            TABLE_NAME,
            null,
            selection,
            selectionArgs,
            null,
            null,
            null
        )

        val tasks = mutableListOf<Reminder>()
        with(cursor) {
            while (moveToNext()) {
                val id = getInt(getColumnIndexOrThrow(COLUMN_ID))
                val taskName = getString(getColumnIndexOrThrow(COLUMN_TASK_NAME))
                val remindTime = getString(getColumnIndexOrThrow(COLUMN_REMIND_TIME))
                val lastTriggeredDate = getString(getColumnIndexOrThrow(COLUMN_LAST_TRIGGERED_DATE))
                val isEnabled = getInt(getColumnIndexOrThrow(COLUMN_IS_ENABLED))
                tasks.add(Reminder(id, taskName, remindTime, lastTriggeredDate, isEnabled))
            }
        }
        cursor.close()
        db.close()
        return tasks
    }

    fun getAllReminders(): List<Reminder> {
        val db = this.readableDatabase
        val cursor = db.query(TABLE_NAME, null, null, null, null, null, "$COLUMN_REMIND_TIME ASC")
        val tasks = mutableListOf<Reminder>()
        with(cursor) {
            while (moveToNext()) {
                val id = getInt(getColumnIndexOrThrow(COLUMN_ID))
                val taskName = getString(getColumnIndexOrThrow(COLUMN_TASK_NAME))
                val remindTime = getString(getColumnIndexOrThrow(COLUMN_REMIND_TIME))
                val lastTriggeredDate = getString(getColumnIndexOrThrow(COLUMN_LAST_TRIGGERED_DATE))
                val isEnabled = getInt(getColumnIndexOrThrow(COLUMN_IS_ENABLED))
                tasks.add(Reminder(id, taskName, remindTime, lastTriggeredDate, isEnabled))
            }
        }
        cursor.close()
        db.close()
        return tasks
    }

    fun deleteTask(taskId: Int) {
        val db = this.writableDatabase
        db.delete(TABLE_NAME, "$COLUMN_ID = ?", arrayOf(taskId.toString()))
        db.close()
    }

    fun updateLastTriggeredDate(taskId: Int, dateStr: String) {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_LAST_TRIGGERED_DATE, dateStr)
        }
        db.update(TABLE_NAME, values, "$COLUMN_ID = ?", arrayOf(taskId.toString()))
        db.close()
    }
}
