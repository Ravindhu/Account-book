package com.example.ledgerapp.backup

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStream
import java.time.Instant
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class TableCount(val table: String, val current: Int, val backup: Int)

/** A decrypted backup, checked and compared with the current data, waiting for the user to confirm. */
class RestorePreview(val json: JSONObject, val createdAt: String, val tables: List<TableCount>)

private const val FORMAT = "account-book-backup"
private const val ROOM_TABLE = "room_master_table"

/** Reads and writes every table. Works on the raw database, so it needs no per-table code. */
object BackupData {

    fun tableNames(db: SupportSQLiteDatabase): List<String> {
        val names = mutableListOf<String>()
        db.query(
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' " +
                "AND name != '$ROOM_TABLE' AND name != 'android_metadata'",
        ).use { cursor ->
            while (cursor.moveToNext()) names.add(cursor.getString(0))
        }
        return names
    }

    fun exportJson(db: SupportSQLiteDatabase, createdAt: Instant = Instant.now()): JSONObject {
        val tables = JSONObject()
        tableNames(db).forEach { tables.put(it, rowsOf(db, it)) }
        return JSONObject()
            .put("format", FORMAT)
            .put("schemaVersion", db.version)
            .put("createdAt", createdAt.toString())
            .put("tables", tables)
    }

    /** Checks a decrypted backup and compares its row counts with the current data. */
    fun preview(db: SupportSQLiteDatabase, json: JSONObject): RestorePreview {
        if (json.optString("format") != FORMAT) throw BackupException("This file is not an Account Book backup.")
        val version = json.optInt("schemaVersion", -1)
        if (version != db.version) {
            throw BackupException(
                "This backup was made by a different app version (database version $version). " +
                    "It can only be restored by a matching version.",
            )
        }
        val backupTables = json.optJSONObject("tables") ?: throw BackupException("This backup is damaged.")
        val current = tableNames(db)
        val names = (current + backupTables.keys().asSequence().toList()).distinct()
        val counts = names.map { table ->
            TableCount(
                table = table,
                current = if (table in current) countRows(db, table) else 0,
                backup = backupTables.optJSONArray(table)?.length() ?: 0,
            )
        }
        return RestorePreview(json, json.optString("createdAt"), counts)
    }

    /** Replaces every table with the backup's rows, all or nothing. */
    fun restore(db: SupportSQLiteDatabase, json: JSONObject) {
        val tables = json.getJSONObject("tables")
        val current = tableNames(db)
        db.execSQL("PRAGMA foreign_keys = OFF")
        db.beginTransaction()
        try {
            current.forEach { db.execSQL("DELETE FROM `$it`") }
            current.forEach { table ->
                val rows: JSONArray = tables.optJSONArray(table) ?: return@forEach
                for (i in 0 until rows.length()) {
                    val row = rows.getJSONObject(i)
                    val values = ContentValues()
                    row.keys().forEach { key -> putValue(values, key, row.get(key)) }
                    db.insert(table, SQLiteDatabase.CONFLICT_REPLACE, values)
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
            db.execSQL("PRAGMA foreign_keys = ON")
        }
    }

    /** One CSV per table, all in one zip. The CSV is plain text, not encrypted. */
    fun exportCsvZip(db: SupportSQLiteDatabase, out: OutputStream) {
        ZipOutputStream(out).use { zip ->
            tableNames(db).forEach { table ->
                val text = StringBuilder()
                db.query("SELECT * FROM `$table`").use { cursor ->
                    text.append(cursor.columnNames.joinToString(",") { csvCell(it) }).append('\n')
                    while (cursor.moveToNext()) {
                        text.append(
                            (0 until cursor.columnCount).joinToString(",") { i ->
                                csvCell(if (cursor.isNull(i)) "" else cursor.getString(i))
                            },
                        ).append('\n')
                    }
                }
                zip.putNextEntry(ZipEntry("$table.csv"))
                zip.write(text.toString().toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
    }

    private fun rowsOf(db: SupportSQLiteDatabase, table: String): JSONArray {
        val rows = JSONArray()
        db.query("SELECT * FROM `$table`").use { cursor ->
            val names = cursor.columnNames
            while (cursor.moveToNext()) {
                val row = JSONObject()
                names.forEachIndexed { i, name ->
                    val value: Any = when (cursor.getType(i)) {
                        Cursor.FIELD_TYPE_NULL -> JSONObject.NULL
                        Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(i)
                        Cursor.FIELD_TYPE_FLOAT -> cursor.getDouble(i)
                        else -> cursor.getString(i)
                    }
                    row.put(name, value)
                }
                rows.put(row)
            }
        }
        return rows
    }

    private fun countRows(db: SupportSQLiteDatabase, table: String): Int =
        db.query("SELECT COUNT(*) FROM `$table`").use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }

    private fun putValue(values: ContentValues, key: String, value: Any) {
        when (value) {
            JSONObject.NULL -> values.putNull(key)
            is Int -> values.put(key, value)
            is Long -> values.put(key, value)
            is Double -> values.put(key, value)
            is Boolean -> values.put(key, value)
            else -> values.put(key, value.toString())
        }
    }

    private fun csvCell(text: String): String = "\"" + text.replace("\"", "\"\"") + "\""
}
