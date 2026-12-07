package com.demonbothosting.mobile

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class HostedBot(
    val id: Long,
    val name: String,
    val template: String,
    val createdAt: Long
)

/**
 * Stores bot project metadata only. Runtime execution and token storage are deliberately
 * separate so this database never contains Discord credentials or arbitrary source code.
 */
class BotDatabase(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE bots (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL COLLATE NOCASE UNIQUE,
                template TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Versioned migrations belong here. Never silently drop user projects.
    }

    fun listBots(): List<HostedBot> {
        val result = mutableListOf<HostedBot>()
        readableDatabase.query(
            TABLE_BOTS,
            arrayOf("id", "name", "template", "created_at"),
            null,
            null,
            null,
            null,
            "created_at DESC, id DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += HostedBot(
                    id = cursor.getLong(0),
                    name = cursor.getString(1),
                    template = cursor.getString(2),
                    createdAt = cursor.getLong(3)
                )
            }
        }
        return result
    }

    @Throws(SQLiteConstraintException::class)
    fun addBot(name: String, template: String): Long {
        val normalizedName = name.trim()
        require(normalizedName.isNotEmpty()) { "Bot name is required." }
        require(normalizedName.length <= MAX_NAME_LENGTH) {
            "Bot name must be $MAX_NAME_LENGTH characters or fewer."
        }
        require(template in ALLOWED_TEMPLATES) { "Unknown bot template." }

        val values = ContentValues().apply {
            put("name", normalizedName)
            put("template", template)
            put("created_at", System.currentTimeMillis())
        }
        return writableDatabase.insertOrThrow(TABLE_BOTS, null, values)
    }

    fun deleteBot(id: Long): Int {
        require(id > 0) { "Invalid bot ID." }
        return writableDatabase.delete("bots", "id = ?", arrayOf(id.toString()))
    }

    companion object {
        private const val DATABASE_NAME = "demon_bot_hosting.db"
        private const val DATABASE_VERSION = 1
        private const val TABLE_BOTS = "bots"
        private const val MAX_NAME_LENGTH = 40
        val ALLOWED_TEMPLATES = setOf("Basic", "Moderation", "Welcome")
    }
}
