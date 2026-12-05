package com.apnakarobar.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import org.json.JSONObject

class ShopDatabase(context: Context) :
    SQLiteOpenHelper(context, "apna_karobar.db", null, 3) {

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
                photo_path TEXT,
                total_sales REAL NOT NULL DEFAULT 0,
                total_paid REAL NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        createTransactionsTable(db)
    }

    private fun createTransactionsTable(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS transactions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                shop_id INTEGER NOT NULL,
                type TEXT NOT NULL CHECK(type IN ('SALE', 'PAYMENT')),
                amount REAL NOT NULL,
                quantity REAL NOT NULL DEFAULT 0,
                unit_price REAL NOT NULL DEFAULT 0,
                note TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL,
                FOREIGN KEY(shop_id) REFERENCES shops(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_transactions_shop_date ON transactions(shop_id, created_at DESC)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) createTransactionsTable(db)
        if (oldVersion < 3) db.execSQL("ALTER TABLE shops ADD COLUMN photo_path TEXT")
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
                        photoPath = cursor.getString(cursor.getColumnIndexOrThrow("photo_path")),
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
            put("photo_path", shop.photoPath)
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
            put("photo_path", shop.photoPath)
            put("total_sales", shop.totalSales)
            put("total_paid", shop.totalPaid)
        }
        writableDatabase.update("shops", values, "id = ?", arrayOf(shop.id.toString()))
    }

    fun addSale(shopId: Long, amount: Double, quantity: Double, unitPrice: Double, note: String) {
        require(amount > 0 && quantity >= 0 && unitPrice >= 0)
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.insertOrThrow("transactions", null, ContentValues().apply {
                put("shop_id", shopId)
                put("type", "SALE")
                put("amount", amount)
                put("quantity", quantity)
                put("unit_price", unitPrice)
                put("note", note)
                put("created_at", System.currentTimeMillis())
            })
            db.execSQL("UPDATE shops SET total_sales = total_sales + ? WHERE id = ?", arrayOf(amount, shopId))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun addPayment(shopId: Long, amount: Double, note: String) {
        require(amount > 0)
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.insertOrThrow("transactions", null, ContentValues().apply {
                put("shop_id", shopId)
                put("type", "PAYMENT")
                put("amount", amount)
                put("quantity", 0)
                put("unit_price", 0)
                put("note", note)
                put("created_at", System.currentTimeMillis())
            })
            db.execSQL("UPDATE shops SET total_paid = total_paid + ? WHERE id = ?", arrayOf(amount, shopId))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getTransactions(shopId: Long): List<ShopTransaction> {
        val result = mutableListOf<ShopTransaction>()
        readableDatabase.query(
            "transactions", null, "shop_id = ?", arrayOf(shopId.toString()),
            null, null, "created_at DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += ShopTransaction(
                    id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                    shopId = cursor.getLong(cursor.getColumnIndexOrThrow("shop_id")),
                    type = cursor.getString(cursor.getColumnIndexOrThrow("type")),
                    amount = cursor.getDouble(cursor.getColumnIndexOrThrow("amount")),
                    quantity = cursor.getDouble(cursor.getColumnIndexOrThrow("quantity")),
                    unitPrice = cursor.getDouble(cursor.getColumnIndexOrThrow("unit_price")),
                    note = cursor.getString(cursor.getColumnIndexOrThrow("note")),
                    createdAt = cursor.getLong(cursor.getColumnIndexOrThrow("created_at"))
                )
            }
        }
        return result
    }

    fun exportJson(): String {
        val root = JSONObject()
        root.put("format", "apna-karobar-backup")
        root.put("version", 2)
        val shopsJson = JSONArray()
        getShops().forEach { shop ->
            shopsJson.put(JSONObject().apply {
                put("id", shop.id)
                put("name", shop.name)
                put("owner", shop.owner)
                put("phone", shop.phone)
                put("latitude", shop.latitude)
                put("longitude", shop.longitude)
                put("notes", shop.notes)
                put("photoPath", shop.photoPath ?: JSONObject.NULL)
                put("totalSales", shop.totalSales)
                put("totalPaid", shop.totalPaid)
                put("createdAt", shop.createdAt)
            })
        }
        root.put("shops", shopsJson)

        val transactionJson = JSONArray()
        readableDatabase.query("transactions", null, null, null, null, null, "created_at ASC").use { cursor ->
            while (cursor.moveToNext()) {
                transactionJson.put(JSONObject().apply {
                    put("id", cursor.getLong(cursor.getColumnIndexOrThrow("id")))
                    put("shopId", cursor.getLong(cursor.getColumnIndexOrThrow("shop_id")))
                    put("type", cursor.getString(cursor.getColumnIndexOrThrow("type")))
                    put("amount", cursor.getDouble(cursor.getColumnIndexOrThrow("amount")))
                    put("quantity", cursor.getDouble(cursor.getColumnIndexOrThrow("quantity")))
                    put("unitPrice", cursor.getDouble(cursor.getColumnIndexOrThrow("unit_price")))
                    put("note", cursor.getString(cursor.getColumnIndexOrThrow("note")))
                    put("createdAt", cursor.getLong(cursor.getColumnIndexOrThrow("created_at")))
                })
            }
        }
        root.put("transactions", transactionJson)
        return root.toString()
    }

    fun restoreJson(json: String) {
        val root = JSONObject(json)
        require(root.getString("format") == "apna-karobar-backup") { "Backup format supported nahi hai." }
        val version = root.getInt("version")
        require(version in 1..2) { "Backup version supported nahi hai." }
        val db = writableDatabase
        db.beginTransaction()
        try {
            val items = root.getJSONArray("shops")
            val restoredShopIds = mutableMapOf<Long, Long>()
            for (index in 0 until items.length()) {
                val item = items.getJSONObject(index)
                val values = ContentValues().apply {
                    put("name", item.optString("name"))
                    put("owner", item.optString("owner"))
                    put("phone", item.optString("phone"))
                    put("latitude", item.getDouble("latitude"))
                    put("longitude", item.getDouble("longitude"))
                    put("notes", item.optString("notes"))
                    put("photo_path", if (item.isNull("photoPath")) null else item.optString("photoPath"))
                    put("total_sales", item.optDouble("totalSales", 0.0))
                    put("total_paid", item.optDouble("totalPaid", 0.0))
                    put("created_at", item.optLong("createdAt", System.currentTimeMillis()))
                }
                val existingId = db.query(
                    "shops", arrayOf("id"),
                    "name = ? AND latitude = ? AND longitude = ?",
                    arrayOf(item.optString("name"), item.getDouble("latitude").toString(), item.getDouble("longitude").toString()),
                    null, null, null, "1"
                ).use { cursor -> if (cursor.moveToFirst()) cursor.getLong(0) else null }

                val localId = if (existingId != null) {
                    db.update("shops", values, "id = ?", arrayOf(existingId.toString()))
                    existingId
                } else {
                    db.insertOrThrow("shops", null, values)
                }
                restoredShopIds[item.getLong("id")] = localId
            }

            if (version >= 2 && root.has("transactions")) {
                val transactions = root.getJSONArray("transactions")
                for (index in 0 until transactions.length()) {
                    val item = transactions.getJSONObject(index)
                    val localShopId = restoredShopIds[item.getLong("shopId")] ?: continue
                    val exists = db.query(
                        "transactions", arrayOf("id"),
                        "shop_id = ? AND type = ? AND amount = ? AND created_at = ? AND note = ?",
                        arrayOf(localShopId.toString(), item.getString("type"), item.getDouble("amount").toString(),
                            item.getLong("createdAt").toString(), item.optString("note")),
                        null, null, null, "1"
                    ).use { cursor -> cursor.moveToFirst() }
                    if (!exists) {
                        db.insertOrThrow("transactions", null, ContentValues().apply {
                            put("shop_id", localShopId)
                            put("type", item.getString("type"))
                            put("amount", item.getDouble("amount"))
                            put("quantity", item.optDouble("quantity", 0.0))
                            put("unit_price", item.optDouble("unitPrice", 0.0))
                            put("note", item.optString("note"))
                            put("created_at", item.getLong("createdAt"))
                        })
                    }
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}
