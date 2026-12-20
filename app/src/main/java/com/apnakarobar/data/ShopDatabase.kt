package com.apnakarobar.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import org.json.JSONObject

class ShopDatabase(context: Context) :
    SQLiteOpenHelper(context, "apna_karobar.db", null, 5) {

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
                category TEXT NOT NULL DEFAULT 'other',
                total_sales REAL NOT NULL DEFAULT 0,
                total_paid REAL NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        createTransactionsTable(db)
        createInventoryTables(db)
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

    private fun createInventoryTables(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS products (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                sku TEXT NOT NULL DEFAULT '',
                unit TEXT NOT NULL DEFAULT 'pcs',
                purchase_price REAL NOT NULL DEFAULT 0,
                sale_price REAL NOT NULL DEFAULT 0,
                stock_quantity REAL NOT NULL DEFAULT 0,
                low_stock_level REAL NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS idx_products_sku ON products(sku) WHERE sku <> ''")
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS stock_movements (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                product_id INTEGER NOT NULL,
                type TEXT NOT NULL CHECK(type IN ('IN','OUT','ADJUST')),
                quantity REAL NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL,
                FOREIGN KEY(product_id) REFERENCES products(id) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_stock_product_date ON stock_movements(product_id, created_at DESC)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) createTransactionsTable(db)
        if (oldVersion < 3) db.execSQL("ALTER TABLE shops ADD COLUMN photo_path TEXT")
        if (oldVersion < 4) createInventoryTables(db)
        if (oldVersion < 5) db.execSQL("ALTER TABLE shops ADD COLUMN category TEXT NOT NULL DEFAULT 'other'")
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
                        category = cursor.getString(cursor.getColumnIndexOrThrow("category")) ?: "other",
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
            put("category", shop.category)
            put("total_sales", shop.totalSales)
            put("total_paid", shop.totalPaid)
            put("created_at", shop.createdAt)
        }
        return writableDatabase.insertOrThrow("shops", null, values)
    }

    fun updateShop(shop: Shop): Int {
        val values = ContentValues().apply {
            put("name", shop.name)
            put("owner", shop.owner)
            put("phone", shop.phone)
            put("latitude", shop.latitude)
            put("longitude", shop.longitude)
            put("notes", shop.notes)
            put("photo_path", shop.photoPath)
            put("category", shop.category)
            put("total_sales", shop.totalSales)
            put("total_paid", shop.totalPaid)
        }
        return writableDatabase.update("shops", values, "id = ?", arrayOf(shop.id.toString()))
    }

    /** Deletes a shop and its ledger rows together to avoid orphaned transactions. */
    fun deleteShop(shopId: Long) {
        require(shopId > 0) { "Shop ID invalid hai." }
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("transactions", "shop_id = ?", arrayOf(shopId.toString()))
            val deleted = db.delete("shops", "id = ?", arrayOf(shopId.toString()))
            check(deleted == 1) { "Shop nahi mili ya pehle hi delete ho chuki hai." }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }


    fun getProducts(): List<Product> {
        val result = mutableListOf<Product>()
        readableDatabase.query("products", null, null, null, null, null, "name COLLATE NOCASE ASC").use { cursor ->
            while (cursor.moveToNext()) result += Product(
                id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                name = cursor.getString(cursor.getColumnIndexOrThrow("name")),
                sku = cursor.getString(cursor.getColumnIndexOrThrow("sku")),
                unit = cursor.getString(cursor.getColumnIndexOrThrow("unit")),
                purchasePrice = cursor.getDouble(cursor.getColumnIndexOrThrow("purchase_price")),
                salePrice = cursor.getDouble(cursor.getColumnIndexOrThrow("sale_price")),
                stockQuantity = cursor.getDouble(cursor.getColumnIndexOrThrow("stock_quantity")),
                lowStockLevel = cursor.getDouble(cursor.getColumnIndexOrThrow("low_stock_level")),
                createdAt = cursor.getLong(cursor.getColumnIndexOrThrow("created_at"))
            )
        }
        return result
    }

    fun saveProduct(product: Product): Long {
        require(product.name.isNotBlank()) { "Product name zaroori hai." }
        require(product.purchasePrice >= 0 && product.salePrice >= 0 && product.lowStockLevel >= 0)
        val values = ContentValues().apply {
            put("name", product.name.trim()); put("sku", product.sku.trim())
            put("unit", product.unit.trim().ifBlank { "pcs" })
            put("purchase_price", product.purchasePrice); put("sale_price", product.salePrice)
            put("stock_quantity", product.stockQuantity); put("low_stock_level", product.lowStockLevel)
            put("created_at", product.createdAt)
        }
        if (product.id != 0L) {
            writableDatabase.update("products", values, "id = ?", arrayOf(product.id.toString()))
            return product.id
        }
        val db = writableDatabase
        db.beginTransaction()
        try {
            val id = db.insertOrThrow("products", null, values)
            if (product.stockQuantity > 0) {
                db.insertOrThrow("stock_movements", null, ContentValues().apply {
                    put("product_id", id); put("type", "IN"); put("quantity", product.stockQuantity)
                    put("note", "Opening stock"); put("created_at", product.createdAt)
                })
            }
            db.setTransactionSuccessful()
            return id
        } finally { db.endTransaction() }
    }

    fun adjustStock(productId: Long, quantity: Double, type: String, note: String) {
        require(quantity > 0 && type in setOf("IN", "OUT"))
        val db = writableDatabase
        db.beginTransaction()
        try {
            val current = db.query("products", arrayOf("stock_quantity"), "id = ?",
                arrayOf(productId.toString()), null, null, null).use { c ->
                check(c.moveToFirst()) { "Product nahi mila." }; c.getDouble(0)
            }
            require(type == "IN" || current >= quantity) { "Stock mein itni quantity mojood nahi." }
            val next = if (type == "IN") current + quantity else current - quantity
            db.execSQL("UPDATE products SET stock_quantity = ? WHERE id = ?", arrayOf(next, productId))
            db.insertOrThrow("stock_movements", null, ContentValues().apply {
                put("product_id", productId); put("type", type); put("quantity", quantity)
                put("note", note); put("created_at", System.currentTimeMillis())
            })
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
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
        root.put("version", 3)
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
                put("category", shop.category)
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
        val productsJson = JSONArray()
        getProducts().forEach { product -> productsJson.put(JSONObject().apply {
            put("id", product.id); put("name", product.name); put("sku", product.sku)
            put("unit", product.unit); put("purchasePrice", product.purchasePrice)
            put("salePrice", product.salePrice); put("stockQuantity", product.stockQuantity)
            put("lowStockLevel", product.lowStockLevel); put("createdAt", product.createdAt)
        }) }
        root.put("products", productsJson)
        val movementsJson = JSONArray()
        readableDatabase.query("stock_movements", null, null, null, null, null, "created_at ASC").use { cursor ->
            while (cursor.moveToNext()) movementsJson.put(JSONObject().apply {
                put("id", cursor.getLong(cursor.getColumnIndexOrThrow("id")))
                put("productId", cursor.getLong(cursor.getColumnIndexOrThrow("product_id")))
                put("type", cursor.getString(cursor.getColumnIndexOrThrow("type")))
                put("quantity", cursor.getDouble(cursor.getColumnIndexOrThrow("quantity")))
                put("note", cursor.getString(cursor.getColumnIndexOrThrow("note")))
                put("createdAt", cursor.getLong(cursor.getColumnIndexOrThrow("created_at")))
            })
        }
        root.put("stockMovements", movementsJson)
        return root.toString()
    }

    fun restoreJson(json: String) {
        val root = JSONObject(json)
        require(root.getString("format") == "apna-karobar-backup") { "Backup format supported nahi hai." }
        val version = root.getInt("version")
        require(version in 1..3) { "Backup version supported nahi hai." }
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
                    put("category", item.optString("category", "other"))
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
            if (version >= 3 && root.has("products")) {
                val products = root.getJSONArray("products")
                val productIds = mutableMapOf<Long, Long>()
                for (index in 0 until products.length()) {
                    val item = products.getJSONObject(index)
                    val sku = item.optString("sku")
                    val existing = if (sku.isNotBlank()) db.query("products", arrayOf("id"), "sku = ?",
                        arrayOf(sku), null, null, null, "1").use { c -> if (c.moveToFirst()) c.getLong(0) else null } else null
                    val values = ContentValues().apply {
                        put("name", item.getString("name")); put("sku", sku)
                        put("unit", item.optString("unit", "pcs"))
                        put("purchase_price", item.optDouble("purchasePrice", 0.0))
                        put("sale_price", item.optDouble("salePrice", 0.0))
                        put("stock_quantity", item.optDouble("stockQuantity", 0.0))
                        put("low_stock_level", item.optDouble("lowStockLevel", 0.0))
                        put("created_at", item.optLong("createdAt", System.currentTimeMillis()))
                    }
                    val localId = if (existing != null) {
                        db.update("products", values, "id = ?", arrayOf(existing.toString())); existing
                    } else db.insertOrThrow("products", null, values)
                    productIds[item.optLong("id")] = localId
                }
                if (root.has("stockMovements")) {
                    val movements = root.getJSONArray("stockMovements")
                    for (index in 0 until movements.length()) {
                        val item = movements.getJSONObject(index)
                        val localProductId = productIds[item.optLong("productId")] ?: continue
                        val exists = db.query("stock_movements", arrayOf("id"),
                            "product_id = ? AND type = ? AND quantity = ? AND created_at = ? AND note = ?",
                            arrayOf(localProductId.toString(), item.getString("type"),
                                item.getDouble("quantity").toString(), item.getLong("createdAt").toString(),
                                item.optString("note")), null, null, null, "1").use { it.moveToFirst() }
                        if (!exists) db.insertOrThrow("stock_movements", null, ContentValues().apply {
                            put("product_id", localProductId); put("type", item.getString("type"))
                            put("quantity", item.getDouble("quantity")); put("note", item.optString("note"))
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
