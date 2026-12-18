package id.djoyo.laundry

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.os.Bundle
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.*
import java.text.NumberFormat
import java.util.Locale

private const val GREEN = "#08473A"
private const val GOLD = "#C6A547"
private const val BG = "#F3F5F3"
private const val DARK = "#24342D"

class Store(context: android.content.Context) :
    SQLiteOpenHelper(context, "djoyo.db", null, 4) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE transaksi (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                pelanggan TEXT, layanan TEXT, berat REAL,
                harga REAL, tanggal TEXT,
                status TEXT DEFAULT 'Diterima',
                satuan TEXT DEFAULT 'kg', catatan TEXT DEFAULT ''
            )
        """)
        createOtherTables(db)
    }

    private fun createOtherTables(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS stok (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nama TEXT, jumlah REAL, satuan TEXT
            )
        """)
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS pengeluaran (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nama TEXT, jumlah REAL, tanggal TEXT
            )
        """)
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS layanan (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nama TEXT, tarif REAL, satuan TEXT DEFAULT 'kg'
            )
        """)

        val c = db.rawQuery("SELECT COUNT(*) FROM layanan", null)
        c.moveToFirst()
        val empty = c.getInt(0) == 0
        c.close()

        if (empty) {
            val defaults = listOf(
                "Cuci Kering" to 7000.0,
                "Cuci Setrika" to 9000.0,
                "Setrika Saja" to 6000.0,
                "Express" to 12000.0
            )
            defaults.forEach {
                val v = ContentValues().apply {
                    put("nama", it.first)
                    put("tarif", it.second)
                }
                db.insert("layanan", null, v)
            }
        }
    }

    private fun addColumnIfMissing(db: SQLiteDatabase, table: String, column: String, definition: String) {
        val c = db.rawQuery("PRAGMA table_info($table)", null)
        var exists = false
        while (c.moveToNext()) if (c.getString(1) == column) exists = true
        c.close()
        if (!exists) db.execSQL("ALTER TABLE $table ADD COLUMN $column $definition")
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        if (oldVersion < 2) {
            db.execSQL(
                "ALTER TABLE transaksi ADD COLUMN status TEXT DEFAULT 'Diterima'"
            )
        }
        if (oldVersion < 3) {
            createOtherTables(db)
        }
        if (oldVersion < 4) {
            addColumnIfMissing(db, "transaksi", "satuan", "TEXT DEFAULT 'kg'")
            addColumnIfMissing(db, "transaksi", "catatan", "TEXT DEFAULT ''")
            addColumnIfMissing(db, "layanan", "satuan", "TEXT DEFAULT 'kg'")
        }
    }
}

class MainActivity : Activity() {

    private lateinit var db: Store
    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout

    private val green = Color.parseColor(GREEN)
    private val gold = Color.parseColor(GOLD)
    private val white = Color.WHITE
    private val dark = Color.parseColor(DARK)
    private val money = NumberFormat.getCurrencyInstance(Locale("id", "ID"))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = Store(this)
        showDashboard()
    }

    private fun dp(v: Int): Int =
        (v * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radius: Int = 15): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    private fun makeText(
        value: String,
        size: Float = 14f,
        color: Int = dark,
        bold: Boolean = false
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(null, Typeface.BOLD)
        }
    }

    private fun makeButton(
        value: String,
        action: () -> Unit
    ): Button {
        return Button(this).apply {
            text = value
            textSize = 14f
            isAllCaps = false
            setTextColor(white)
            background = rounded(green, 12)
            setPadding(dp(10), dp(4), dp(10), dp(4))
            setOnClickListener { action() }
        }
    }

    private fun makeCard(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = rounded(white, 16)
            elevation = dp(2).toFloat()
        }
    }

    private fun gap(height: Int = 12): View {
        return View(this).apply {
            layoutParams = LinearLayout.LayoutParams(1, dp(height))
        }
    }

    private fun addLabel(
        parent: LinearLayout,
        value: String,
        size: Float = 14f,
        color: Int = dark,
        bold: Boolean = false
    ) {
        parent.addView(makeText(value, size, color, bold))
    }

    private fun field(
        parent: LinearLayout,
        hint: String,
        numeric: Boolean = false
    ): EditText {
        val e = EditText(this).apply {
            this.hint = hint
            textSize = 15f
            setSingleLine(true)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = rounded(Color.parseColor("#EDF1ED"), 10)
            if (numeric) inputType = 8194
        }
        parent.addView(e, LinearLayout.LayoutParams(-1, dp(54)).apply {
            bottomMargin = dp(10)
        })
        return e
    }

    private fun rupiah(value: Double): String = money.format(value)

    private fun total(sql: String): Double {
        val c = db.readableDatabase.rawQuery(sql, null)
        val result = if (c.moveToFirst()) c.getDouble(0) else 0.0
        c.close()
        return result
    }

    private fun count(sql: String): Int {
        val c = db.readableDatabase.rawQuery(sql, null)
        val result = if (c.moveToFirst()) c.getInt(0) else 0
        c.close()
        return result
    }

    private fun setup(title: String) {
        window.statusBarColor = green
        window.navigationBarColor = white
        window.decorView.systemUiVisibility = 0

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor(BG))
            fitsSystemWindows = true
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(18))
            background = rounded(green, 0)
        }

        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val logo = TextView(this).apply {
            text = "D"
            textSize = 31f
            setTypeface(null, Typeface.BOLD)
            setTextColor(green)
            gravity = Gravity.CENTER
            background = rounded(gold, 50)
        }

        brand.addView(logo, LinearLayout.LayoutParams(dp(62), dp(62)))

        val brandName = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), 0, 0, 0)
        }

        brandName.addView(makeText("DJOYO LAUNDRY", 24f, white, true))
        brandName.addView(
            makeText("Laundry Management System", 13f,
                Color.parseColor("#DDE9E2"))
        )
        brand.addView(brandName)

        header.addView(brand)
        header.addView(gap(15))
        header.addView(makeText(title, 19f, white, true))
        root.addView(header)

        val scroll = ScrollView(this).apply {
            clipToPadding = false
            isFillViewport = true
        }

        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(18), dp(16), dp(25))
        }

        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(5), dp(7), dp(5), dp(7))
            setBackgroundColor(white)
        }

        val menus = listOf(
            "Home" to { showDashboard() },
            "Transaksi" to { showTransaction() },
            "Status" to { showStatus() },
            "Laporan" to { showReport() }
        )

        menus.forEach { item ->
            val t = makeText(item.first, 13f, green, true)
            t.gravity = Gravity.CENTER
            t.setPadding(dp(5), dp(12), dp(5), dp(12))
            t.setOnClickListener { item.second() }
            nav.addView(t, LinearLayout.LayoutParams(0, -2, 1f))
        }

        root.addView(nav)
        setContentView(root)
    }

    private fun heading(value: String) {
        content.addView(makeText(value, 18f, green, true))
        content.addView(gap(10))
    }

    private fun infoCard(label: String, value: String) {
        val c = makeCard()
        addLabel(c, label, 13f, Color.GRAY, true)
        c.addView(gap(5))
        addLabel(c, value, 23f, green, true)
        content.addView(c)
        content.addView(gap(11))
    }

    private fun menuButton(label: String, action: () -> Unit) {
        content.addView(
            makeButton(label, action),
            LinearLayout.LayoutParams(-1, dp(54)).apply {
                bottomMargin = dp(10)
            }
        )
    }

    private fun showDashboard() {
        setup("Dashboard")
        heading("Ringkasan Usaha")

        infoCard("TOTAL OMZET", rupiah(
            total("SELECT COALESCE(SUM(harga),0) FROM transaksi")
        ))
        infoCard("TOTAL PESANAN", "${count(
            "SELECT COUNT(*) FROM transaksi"
        )} Order")
        infoCard("CUCIAN BELUM DIAMBIL", "${count(
            "SELECT COUNT(*) FROM transaksi WHERE status != 'Sudah Diambil'"
        )} Order")

        heading("Menu Utama")
        menuButton("✦   Kelola Layanan") { showServices() }
        menuButton("＋   Transaksi Baru") { showTransaction() }
        menuButton("♙   Data Pelanggan") { showCustomers() }
        menuButton("▣   Status Cucian") { showStatus() }
        menuButton("▤   Stok Bahan") { showStock() }
        menuButton("▧   Pengeluaran") { showExpenses() }
        menuButton("▥   Laporan Keuangan") { showReport() }
    }

    private fun showServices() {
        setup("Kelola Layanan")
        heading("Tambah Layanan")

        val name = field(content, "Nama layanan")
        val price = field(content, "Tarif (Rp)", true)
        val unit = Spinner(this)
        unit.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, listOf("kg", "pcs", "m²"))
        content.addView(unit, LinearLayout.LayoutParams(-1, dp(52)))
        content.addView(gap())

        menuButton("SIMPAN LAYANAN") {
            val n = name.text.toString().trim()
            val p = price.text.toString().toDoubleOrNull()

            if (n.isEmpty() || p == null || p <= 0) {
                Toast.makeText(this, "Isi nama dan tarif dengan benar",
                    Toast.LENGTH_SHORT).show()
                return@menuButton
            }

            val v = ContentValues().apply {
                put("nama", n)
                put("tarif", p)
                put("satuan", unit.selectedItem.toString())
            }
            db.writableDatabase.insert("layanan", null, v)
            showServices()
        }

        heading("Daftar Layanan")
        val c = db.readableDatabase.rawQuery(
            "SELECT id,nama,tarif,satuan FROM layanan ORDER BY nama", null
        )

        while (c.moveToNext()) {
            val id = c.getInt(0)
            val n = c.getString(1)
            val p = c.getDouble(2)
            val u = c.getString(3) ?: "kg"

            val item = makeCard()
            addLabel(item, n, 17f, green, true)
            addLabel(item, "Tarif: ${rupiah(p)} / $u")
            item.addView(gap(8))

            item.addView(makeButton("UBAH LAYANAN") {
                editService(id, n, p, u)
            })
            item.addView(gap(5))
            item.addView(makeButton("HAPUS LAYANAN") {
                AlertDialog.Builder(this)
                    .setTitle("Hapus layanan?")
                    .setMessage("Hapus $n dari daftar layanan?")
                    .setNegativeButton("Batal", null)
                    .setPositiveButton("Hapus") { _, _ ->
                        db.writableDatabase.delete(
                            "layanan", "id=?", arrayOf(id.toString())
                        )
                        showServices()
                    }.show()
            })

            content.addView(item)
            content.addView(gap())
        }
        c.close()
    }

    private fun editService(id: Int, oldName: String, oldPrice: Double, oldUnit: String) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(5))
        }
        val n = EditText(this).apply { setText(oldName) }
        val p = EditText(this).apply {
            setText(oldPrice.toLong().toString())
            hint = "Tarif per kg"
            inputType = 8194
        }
        val unit = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, listOf("kg", "pcs", "m²"))
            setSelection(listOf("kg", "pcs", "m²").indexOf(oldUnit).coerceAtLeast(0))
        }
        box.addView(n)
        box.addView(p)
        box.addView(unit)

        AlertDialog.Builder(this)
            .setTitle("Ubah Layanan")
            .setView(box)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Simpan") { _, _ ->
                val name = n.text.toString().trim()
                val price = p.text.toString().toDoubleOrNull()
                if (name.isNotEmpty() && price != null && price > 0) {
                    val v = ContentValues().apply {
                        put("nama", name)
                        put("tarif", price)
                        put("satuan", unit.selectedItem.toString())
                    }
                    db.writableDatabase.update(
                        "layanan", v, "id=?", arrayOf(id.toString())
                    )
                    showServices()
                }
            }.show()
    }

    private fun showTransaction() {
        setup("Transaksi Baru")
        heading("Data Pesanan")

        val customer = field(content, "Nama pelanggan")

        val serviceNames = mutableListOf<String>()
        val servicePrices = mutableListOf<Double>()
        val serviceUnits = mutableListOf<String>()
        val c = db.readableDatabase.rawQuery(
            "SELECT nama,tarif,satuan FROM layanan ORDER BY nama", null
        )
        while (c.moveToNext()) {
            serviceNames.add(c.getString(0))
            servicePrices.add(c.getDouble(1))
            serviceUnits.add(c.getString(2) ?: "kg")
        }
        c.close()

        if (serviceNames.isEmpty()) {
            serviceNames.add("Belum ada layanan")
            servicePrices.add(0.0)
            serviceUnits.add("kg")
        }

        val spinner = Spinner(this)
        spinner.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, serviceNames
        )
        content.addView(spinner, LinearLayout.LayoutParams(-1, dp(52)))
        content.addView(gap())

        val amountField = field(content, "Jumlah (kg / pcs / m²)", true)
        val unitLabel = makeText("Satuan: kg", 13f, green, true)
        content.addView(unitLabel)
        val price = field(content, "Total harga (Rp)", true)
        val note = field(content, "Catatan pesanan (opsional)")

        fun calculate() {
            val qty = amountField.text.toString().toDoubleOrNull()
            val index = spinner.selectedItemPosition
            if (index in serviceUnits.indices) unitLabel.text = "Satuan: ${serviceUnits[index]}"
            if (qty != null && index in servicePrices.indices) {
                price.setText((qty * servicePrices[index]).toLong().toString())
            }
        }

        spinner.onItemSelectedListener = object :
            android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(
                parent: android.widget.AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                calculate()
            }
        }

        amountField.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) calculate()
        }

        menuButton("SIMPAN TRANSAKSI") {
            val n = customer.text.toString().trim()
            val qty = amountField.text.toString().toDoubleOrNull()
            val amount = price.text.toString().toDoubleOrNull()
            val index = spinner.selectedItemPosition

            if (n.isEmpty() || qty == null || amount == null ||
                qty <= 0 || amount <= 0 || index !in servicePrices.indices || servicePrices[index] <= 0) {
                Toast.makeText(this, "Lengkapi data transaksi",
                    Toast.LENGTH_SHORT).show()
                return@menuButton
            }

            val v = ContentValues().apply {
                put("pelanggan", n)
                put("layanan", spinner.selectedItem.toString())
                put("berat", qty)
                put("harga", amount)
                put("satuan", serviceUnits[index])
                put("catatan", note.text.toString().trim())
                put("tanggal", System.currentTimeMillis().toString())
                put("status", "Diterima")
            }
            db.writableDatabase.insert("transaksi", null, v)
            Toast.makeText(this, "Transaksi berhasil disimpan",
                Toast.LENGTH_SHORT).show()
            showDashboard()
        }

        heading("Riwayat Transaksi")
        showTransactionList()
    }

    private fun showTransactionList() {
        val c = db.readableDatabase.rawQuery(
            "SELECT id,pelanggan,layanan,berat,harga,status,satuan,catatan FROM transaksi ORDER BY id DESC",
            null
        )
        while (c.moveToNext()) {
            val item = makeCard()
            addLabel(item, "#${c.getInt(0)} - ${c.getString(1)}",
                16f, green, true)
            addLabel(item, "${c.getString(2)} • ${c.getDouble(3)} ${c.getString(6) ?: "kg"}")
            addLabel(item, rupiah(c.getDouble(4)), 15f, green, true)
            addLabel(item, "Status: ${c.getString(5)}", 13f, Color.GRAY)
            val noteText = c.getString(7) ?: ""
            if (noteText.isNotBlank()) addLabel(item, "Catatan: $noteText", 13f, Color.DKGRAY)
            val receiptId = c.getInt(0)
            val customer = c.getString(1)
            val service = c.getString(2)
            val qty = c.getDouble(3)
            val totalPrice = c.getDouble(4)
            val status = c.getString(5)
            val unit = c.getString(6) ?: "kg"
            item.addView(gap(6))
            item.addView(makeButton("CETAK NOTA • 2 SALINAN") {
                printReceipt(receiptId, customer, service, qty, unit, totalPrice, status, noteText)
            })
            content.addView(item)
            content.addView(gap())
        }
        c.close()
    }

    private fun showCustomers() {
        setup("Data Pelanggan")
        heading("Daftar Pelanggan")

        val c = db.readableDatabase.rawQuery(
            "SELECT pelanggan,COUNT(*) FROM transaksi GROUP BY pelanggan ORDER BY pelanggan",
            null
        )
        while (c.moveToNext()) {
            val item = makeCard()
            addLabel(item, c.getString(0), 16f, green, true)
            addLabel(item, "Total pesanan: ${c.getInt(1)} kali")
            content.addView(item)
            content.addView(gap())
        }
        c.close()
    }

    private fun showStatus() {
        setup("Status Cucian")
        heading("Daftar Pesanan")

        val c = db.readableDatabase.rawQuery(
            "SELECT id,pelanggan,layanan,status FROM transaksi ORDER BY id DESC",
            null
        )

        while (c.moveToNext()) {
            val id = c.getInt(0)
            val item = makeCard()
            addLabel(item, "#$id - ${c.getString(1)}", 16f, green, true)
            addLabel(item, c.getString(2))
            addLabel(item, "Status: ${c.getString(3)}")
            item.addView(gap())

            item.addView(makeButton("UBAH STATUS") {
                val statuses = arrayOf(
                    "Diterima", "Dicuci", "Dikeringkan",
                    "Disetrika", "Selesai", "Sudah Diambil"
                )
                AlertDialog.Builder(this)
                    .setTitle("Status Pesanan #$id")
                    .setItems(statuses) { _, which ->
                        val v = ContentValues().apply {
                            put("status", statuses[which])
                        }
                        db.writableDatabase.update(
                            "transaksi", v, "id=?", arrayOf(id.toString())
                        )
                        showStatus()
                    }.show()
            })
            content.addView(item)
            content.addView(gap())
        }
        c.close()
    }

    private fun showStock() {
        setup("Stok Bahan")
        heading("Tambah Stok")

        val name = field(content, "Nama bahan")
        val amount = field(content, "Jumlah stok", true)
        val unit = field(content, "Satuan (liter, kg, pcs)")

        menuButton("SIMPAN STOK") {
            val n = name.text.toString().trim()
            val a = amount.text.toString().toDoubleOrNull()
          
            val u = unit.text.toString().trim()

            if (n.isEmpty() || a == null || a <= 0 || u.isEmpty()) {
                Toast.makeText(this, "Lengkapi data stok",
                    Toast.LENGTH_SHORT).show()
                return@menuButton
            }

            val v = ContentValues().apply {
                put("nama", n)
                put("jumlah", a)
                put("satuan", u)
            }

            db.writableDatabase.insert("stok", null, v)
            Toast.makeText(this, "Stok berhasil disimpan",
                Toast.LENGTH_SHORT).show()
            showStock()
        }

        heading("Daftar Stok")

        val c = db.readableDatabase.rawQuery(
            "SELECT id,nama,jumlah,satuan FROM stok ORDER BY nama",
            null
        )

        while (c.moveToNext()) {
            val item = makeCard()
            addLabel(item, c.getString(1), 16f, green, true)
            addLabel(item, "${c.getDouble(2)} ${c.getString(3)}")

            content.addView(item)
            content.addView(gap())
        }
        c.close()
    }

    private fun showExpenses() {
        setup("Pengeluaran")
        heading("Catat Pengeluaran")

        val name = field(content, "Nama pengeluaran")
        val amount = field(content, "Jumlah pengeluaran (Rp)", true)

        menuButton("SIMPAN PENGELUARAN") {
            val n = name.text.toString().trim()
            val a = amount.text.toString().toDoubleOrNull()

            if (n.isEmpty() || a == null || a <= 0) {
                Toast.makeText(this, "Lengkapi data pengeluaran",
                    Toast.LENGTH_SHORT).show()
                return@menuButton
            }

            val v = ContentValues().apply {
                put("nama", n)
                put("jumlah", a)
                put("tanggal", System.currentTimeMillis().toString())
            }

            db.writableDatabase.insert("pengeluaran", null, v)

            Toast.makeText(this, "Pengeluaran berhasil disimpan",
                Toast.LENGTH_SHORT).show()
            showExpenses()
        }

        heading("Riwayat Pengeluaran")

        val c = db.readableDatabase.rawQuery(
            "SELECT nama,jumlah FROM pengeluaran ORDER BY id DESC",
            null
        )

        while (c.moveToNext()) {
            val item = makeCard()
            addLabel(item, c.getString(0), 16f, green, true)
            addLabel(item, rupiah(c.getDouble(1)), 15f, dark)
            content.addView(item)
            content.addView(gap())
        }
        c.close()
    }

    
private fun showReport() {
    setup("Laporan Keuangan")

    heading("Ringkasan Keuangan")

    val omzet = total(
        "SELECT COALESCE(SUM(harga),0) FROM transaksi"
    )

    val pengeluaran = total(
        "SELECT COALESCE(SUM(jumlah),0) FROM pengeluaran"
    )

    val laba = omzet - pengeluaran

    infoCard("TOTAL OMZET", rupiah(omzet))
    infoCard("TOTAL PENGELUARAN", rupiah(pengeluaran))
    infoCard("ESTIMASI LABA", rupiah(laba))

    heading("Ringkasan Operasional")

    val totalPesanan = count(
        "SELECT COUNT(*) FROM transaksi"
    )

    val pesananSelesai = count(
        "SELECT COUNT(*) FROM transaksi WHERE status='Selesai' OR status='Sudah Diambil'"
    )

    val belumDiambil = count(
        "SELECT COUNT(*) FROM transaksi WHERE status!='Sudah Diambil'"
    )

    infoCard("TOTAL PESANAN", "$totalPesanan Order")
    infoCard("PESANAN SELESAI", "$pesananSelesai Order")
    infoCard("PESANAN BELUM DIAMBIL", "$belumDiambil Order")

    heading("Rincian Pengeluaran")

    val cursor = db.readableDatabase.rawQuery(
        "SELECT nama,jumlah FROM pengeluaran ORDER BY id DESC",
        null
    )

    while (cursor.moveToNext()) {
        val item = makeCard()
        addLabel(item, cursor.getString(0), 15f, green, true)
        addLabel(item, rupiah(cursor.getDouble(1)))
        content.addView(item)
        content.addView(gap())
    }

        cursor.close()
    }

    private fun printReceipt(id: Int, customer: String, service: String, qty: Double,
                             unit: String, totalPrice: Double, status: String, note: String) {
        val html = """
            <html><head><meta name="viewport" content="width=device-width, initial-scale=1">
            <style>body{font-family:Arial;padding:18px;color:#222}h2{text-align:center;color:#08473A}
            .line{border-top:1px dashed #555;margin:12px 0}.row{display:flex;justify-content:space-between;margin:8px 0}
            .copy{page-break-after:always}</style></head><body>
            ${receiptCopy(id, customer, service, qty, unit, totalPrice, status, note)}
            <div class="copy"></div>
            ${receiptCopy(id, customer, service, qty, unit, totalPrice, status, note)}
            </body></html>
        """.trimIndent()
        AlertDialog.Builder(this)
            .setTitle("Pilih ukuran nota")
            .setItems(arrayOf("Kertas kecil / thermal 58 mm", "Kertas A4")) { _, choice ->
                val media = if (choice == 0) {
                    PrintAttributes.MediaSize("DJOYO_58MM", "Thermal 58 mm", 2283, 7874)
                } else PrintAttributes.MediaSize.ISO_A4
                val web = WebView(this)
                web.webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView, url: String?) {
                        val manager = getSystemService(Context.PRINT_SERVICE) as PrintManager
                        val adapter = view.createPrintDocumentAdapter("Nota-Djoyo-$id")
                        manager.print("Nota-Djoyo-$id", adapter,
                            PrintAttributes.Builder().setMediaSize(media)
                                .setMinMargins(PrintAttributes.Margins.NO_MARGINS).build())
                    }
                }
                web.loadDataWithBaseURL(null, html, "text/HTML", "UTF-8", null)
            }.setNegativeButton("Batal", null).show()
    }

    private fun receiptCopy(id: Int, customer: String, service: String, qty: Double,
                            unit: String, totalPrice: Double, status: String, note: String): String {
        val safeCustomer = customer.replace("&", "&amp;").replace("<", "&lt;")
        val safeNote = note.replace("&", "&amp;").replace("<", "&lt;")
        return """<section><h2>DJOYO LAUNDRY</h2><center>NOTA PESANAN</center><div class="line"></div>
            <p>No. Nota: $id</p><p>Pelanggan: $safeCustomer</p><p>Layanan: $service</p>
            <p>Jumlah: $qty $unit</p><div class="line"></div><h3>Total: ${rupiah(totalPrice)}</h3>
            <p>Status: $status</p><p>Catatan: ${safeNote.ifBlank { "-" }}</p>
            <div class="line"></div><center>Terima kasih</center></section>"""
    }

}
