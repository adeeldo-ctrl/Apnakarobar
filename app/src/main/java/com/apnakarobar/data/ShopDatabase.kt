package com.apnakarobar.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import org.json.JSONObject

class ShopDatabase(context: Context) :
    SQLiteOpenHelper(context, "apna_karobar.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE shops (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL DEFAULT '',
                owner TEXT NOT NULL DEFAULT '',
                phone TEXT NOT NULL DEFAULT '',
                latitude REAL NOT NULL,
                longitude REAL NOT NULL,
                notes TEXT NOT NULL DEFAULT '',
                total_sales REAL NOT NULL DEFAULT 0,
                total_paid REAL NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Future schema changes must use explicit, non-destructive migrations.
    }

    fun getShops(): List<Shop> {
        val result = mutableListOf<Shop>()
        readableDatabase.query("shops", null, null, null, null, null, "created_at DESC")
            .use { cursor ->
                while (cursor.moveToNext()) {
                    result += Shop(
                        id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                        name = cursor.getString(cursor.getColumnIndexOrThrow("name")),
                        owner = cursor.getString(cursor.getColumnIndexOrThrow("owner")),
                        phone = cursor.getString(cursor.getColumnIndexOrThrow("phone")),
                        latitude = cursor.getDouble(cursor.getColumnIndexOrThrow("latitude")),
                        longitude = cursor.getDouble(cursor.getColumnIndexOrThrow("longitude")),
                        notes = cursor.getString(cursor.getColumnIndexOrThrow("notes")),
                        totalSales = cursor.getDouble(cursor.getColumnIndexOrThrow("total_sales")),
                        totalPaid = cursor.getDouble(cursor.getColumnIndexOrThrow("total_paid")),
                        createdAt = cursor.getLong(cursor.getColumnIndexOrThrow("created_at"))
                    )
                }
            }
        return result
    }

    fun insertShop(shop: Shop): Long {
        val values = ContentValues().apply {
            put("name", shop.name)
            put("owner", shop.owner)
            put("phone", shop.phone)
            put("latitude", shop.latitude)
            put("longitude", shop.longitude)
            put("notes", shop.notes)
            put("total_sales", shop.totalSales)
            put("total_paid", shop.totalPaid)
            put("created_at", shop.createdAt)
        }
        return writableDatabase.insertOrThrow("shops", null, values)
    }

    fun updateShop(shop: Shop) {
        val values = ContentValues().apply {
            put("name", shop.name)
            put("owner", shop.owner)
            put("phone", shop.phone)
            put("latitude", shop.latitude)
            put("longitude", shop.longitude)
            put("notes", shop.notes)
            put("total_sales", shop.totalSales)
            put("total_paid", shop.totalPaid)
        }
        writableDatabase.update("shops", values, "id = ?", arrayOf(shop.id.toString()))
    }

    fun exportJson(): String {
        val root = JSONObject()
        root.put("format", "apna-karobar-backup")
        root.put("version", 1)
        val items = JSONArray()
        getShops().forEach { shop ->
            items.put(JSONObject().apply {
                put("id", shop.id)
                put("name", shop.name)
                put("owner", shop.owner)
                put("phone", shop.phone)
                put("latitude", shop.latitude)
                put("longitude", shop.longitude)
                put("notes", shop.notes)
                put("totalSales", shop.totalSales)
                put("totalPaid", shop.totalPaid)
                put("createdAt", shop.createdAt)
            })
        }
        root.put("shops", items)
        return root.toString()
    }

    fun restoreJson(json: String) {
        val root = JSONObject(json)
        require(root.getString("format") == "apna-karobar-backup") { "Backup format supported nahi hai." }
        require(root.getInt("version") == 1) { "Backup version supported nahi hai." }
        val items = root.getJSONArray("shops")
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (index in 0 until items.length()) {
                val item = items.getJSONObject(index)
                val values = ContentValues().apply {
                    put("id", item.getLong("id"))
                    put("name", item.optString("name"))
                    put("owner", item.optString("owner"))
                    put("phone", item.optString("phone"))
                    put("latitude", item.getDouble("latitude"))
                    put("longitude", item.getDouble("longitude"))
                    put("notes", item.optString("notes"))
                    put("total_sales", item.optDouble("totalSales", 0.0))
                    put("total_paid", item.optDouble("totalPaid", 0.0))
                    put("created_at", item.optLong("createdAt", System.currentTimeMillis()))
                }
                // Merge by shop identity rather than numeric row ID. This avoids
                // overwriting an unrelated local shop whose ID happens to match.
                val existingId = db.query(
                    "shops",
                    arrayOf("id"),
                    "name = ? AND latitude = ? AND longitude = ?",
                    arrayOf(item.optString("name"), item.getDouble("latitude").toString(), item.getDouble("longitude").toString()),
                    null, null, null, "1"
                ).use { cursor ->
                    if (cursor.moveToFirst()) cursor.getLong(0) else null
                }
                if (existingId != null) {
                    values.remove("id")
                    db.update("shops", values, "id = ?", arrayOf(existingId.toString()))
                } else {
                    values.remove("id")
                    db.insertOrThrow("shops", null, values)
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}
