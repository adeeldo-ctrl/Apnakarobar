package com.apnakarobar.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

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
        // Keep customer data safe; add explicit migrations when the schema changes.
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
}
