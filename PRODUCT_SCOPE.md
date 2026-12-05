# Apna Karobar — Product Scope

Apna Karobar is an offline-first Android business notebook for independent shopkeepers and field sellers. Business/customer data stays on the seller's phone. There is no cloud account, cloud database, or automatic upload.

## Core rules
- Local-first SQLite storage; the app remains usable without internet for business records.
- Network access is used only for online maps and optional map-area downloads.
- User-controlled encrypted backup/restore is the only supported way to move business data between phones.
- No broad storage permission. Use Android Photo Picker and Storage Access Framework; keep app-owned photos in private app storage.
- Ask for location/camera access only when the user invokes the related feature.
- Show clear confirmation before destructive actions; never silently discard business records.
- Amounts use Pakistani Rupees (PKR), with configurable currency formatting in a later settings release.

## Functional modules

### 1. Shop and customer directory
- Save a shop by map tap or GPS; allow completing details later.
- Shop name, owner/contact, phone, address/landmark, notes, coordinates, and optional photos.
- Search and filter by shop, owner, phone, due balance, and recent activity.
- Shop detail timeline with sales, payments, purchases, and notes.
- Edit, archive, and safely delete with confirmation.

### 2. Map and field work
- MapLibre with visible map attribution and an offline-download-permitted tile provider.
- Shop markers, selected-shop details, current location, and navigation hand-off to installed map apps.
- User-initiated offline area downloads with provider limits respected.
- Business records remain available even when map tiles are unavailable.

### 3. Products and inventory
- Product catalogue with name, SKU/barcode, unit, purchase cost, sale price, and opening stock.
- Stock in/out adjustments with reason and timestamp.
- Purchase entries increase stock; sales reduce stock.
- Low-stock alerts, stock valuation, and inventory movement history.
- Prevent negative stock by default, with an explicit override setting.

### 4. Sales and customer ledger
- Cash/credit sales with line items, quantity, unit price, discount, and notes.
- Customer payments, partial payments, and outstanding balances.
- Printable/shareable receipt and customer statement.
- Due ageing and follow-up notes.
- Corrections recorded as reversals/adjustments rather than silently rewriting history.

### 5. Suppliers and purchasing
- Supplier directory and contact details.
- Purchase invoices, item quantities, cost, and payment status.
- Supplier payable ledger and payment history.
- Purchase returns and stock reconciliation.

### 6. Expenses and cashbook
- Expense categories, amount, date, payment method, and notes/photo receipt.
- Cash-in/cash-out ledger and opening cash balance.
- Daily closing summary and cash difference entry.

### 7. Reports
- Daily/weekly/monthly sales and collections.
- Outstanding customer dues and supplier payables.
- Gross profit based on recorded item cost; clearly distinguish gross profit from net profit.
- Expenses, cashbook, stock-on-hand, low-stock, and best-selling products.
- Date filters and export/share to CSV or PDF.

### 8. Photos and documents
- Attach shop, product, and expense receipt photos using Android Photo Picker or in-app camera.
- Store files in app-private storage and resize/compress safely.
- Include photo files in encrypted backups; restore them with their records.
- Handle missing files gracefully and offer cleanup of unreferenced files.

### 9. Backup, restore, and portability
- Password-protected authenticated encryption.
- Backup includes shops, contacts, products, stock movements, sales, purchases, ledgers, expenses, settings, and linked photos.
- User chooses backup destination and restore source through Android document picker.
- Validate the complete backup before applying it; merge safely and avoid duplicate transactions.
- Provide a backup summary (record counts, file size, date) and clear password-loss warning.

### 10. Settings, safety, and usability
- Urdu/English-ready strings, readable touch targets, and accessible contrast.
- PKR formatting, date format, shop/business profile, and receipt preferences.
- Local app lock/PIN or device biometric gate as an optional privacy feature.
- Database migrations that preserve existing users' records.
- Export all records, clear app data, and reset options with explicit confirmation.
- No analytics or customer-data telemetry by default.

## Delivery order
1. Finish shop photos: picker + camera flow, private storage, database migration, and photo-inclusive encrypted backup.
2. Add products and inventory movements.
3. Add itemized sales, customer ledger, receipts, and due ageing.
4. Add suppliers and purchase/payable ledger.
5. Add expenses and cashbook.
6. Add reports and CSV/PDF exports.
7. Add settings, app lock, language readiness, and final UX polish.

## Definition of done
A feature is complete only when its data persists across app restarts, participates in backup/restore where relevant, has a safe schema migration, and the Android build succeeds. Do not label a feature complete merely because its screen or permission declaration exists.
