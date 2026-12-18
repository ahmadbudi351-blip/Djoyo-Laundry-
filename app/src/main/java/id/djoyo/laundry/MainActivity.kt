package id.djoyo.laundry

import android.app.Activity
import android.app.AlertDialog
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
    SQLiteOpenHelper(context, "djoyo.db", null, 3) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE transaksi (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                pelanggan TEXT, layanan TEXT, berat REAL,
                harga REAL, tanggal TEXT,
                status TEXT DEFAULT 'Diterima'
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
                nama TEXT, tarif REAL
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
        val price = field(content, "Tarif per kilogram (Rp)", true)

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
            }
            db.writableDatabase.insert("layanan", null, v)
            showServices()
        }

        heading("Daftar Layanan")
        val c = db.readableDatabase.rawQuery(
            "SELECT id,nama,tarif FROM layanan ORDER BY nama", null
        )

        while (c.moveToNext()) {
            val id = c.getInt(0)
            val n = c.getString(1)
            val p = c.getDouble(2)

            val item = makeCard()
            addLabel(item, n, 17f, green, true)
            addLabel(item, "Tarif: ${rupiah(p)} / kg")
            item.addView(gap(8))

            item.addView(makeButton("UBAH LAYANAN") {
                editService(id, n, p)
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

    private fun editService(id: Int, oldName: String, oldPrice: Double) {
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
        box.addView(n)
        box.addView(p)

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
        val c = db.readableDatabase.rawQuery(
            "SELECT nama,tarif FROM layanan ORDER BY nama", null
        )
        while (c.moveToNext()) {
            serviceNames.add(c.getString(0))
            servicePrices.add(c.getDouble(1))
        }
        c.close()

        if (serviceNames.isEmpty()) {
            serviceNames.add("Belum ada layanan")
            servicePrices.add(0.0)
        }

        val spinner = Spinner(this)
        spinner.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, serviceNames
        )
        content.addView(spinner, LinearLayout.LayoutParams(-1, dp(52)))
        content.addView(gap())

        val weight = field(content, "Berat cucian (kg)", true)
        val price = field(content, "Total harga (Rp)", true)

        fun calculate() {
            val kg = weight.text.toString().toDoubleOrNull()
            val index = spinner.selectedItemPosition
            if (kg != null && index in servicePrices.indices) {
                price.setText((kg * servicePrices[index]).toLong().toString())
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

        weight.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) calculate()
        }

        menuButton("SIMPAN TRANSAKSI") {
            val n = customer.text.toString().trim()
            val kg = weight.text.toString().toDoubleOrNull()
            val amount = price.text.toString().toDoubleOrNull()

            if (n.isEmpty() || kg == null || amount == null ||
                kg <= 0 || amount <= 0 || servicePrices[spinner.selectedItemPosition] <= 0) {
                Toast.makeText(this, "Lengkapi data transaksi",
                    Toast.LENGTH_SHORT).show()
                return@menuButton
            }

            val v = ContentValues().apply {
                put("pelanggan", n)
                put("layanan", spinner.selectedItem.toString())
                put("berat", kg)
                put("harga", amount)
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
            "SELECT id,pelanggan,layanan,berat,harga,status FROM transaksi ORDER BY id DESC",
            null
        )
        while (c.moveToNext()) {
            val item = makeCard()
            addLabel(item, "#${c.getInt(0)} - ${c.getString(1)}",
                16f, green, true)
            addLabel(item, "${c.getString(2)} • ${c.getDouble(3)} kg")
            addLabel(item, rupiah(c.getDouble(4)), 15f, green, true)
            addLabel(item, "Status: ${c.getString(5)}", 13f, Color.GRAY)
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

        infoCard(
            "TOTAL PESANAN",
            "${count("SELECT COUNT(*) FROM transaksi")} Order"
        )

        infoCard(
            "PESANAN SELESAI",
            "${count("SELECT COUNT(*) FROM transaksi WHERE status='Selesai' OR status='Sudah Diambil')} Order"
        )

        infoCard(
            "PESANAN BELUM DIAMBIL",
            "${count("SELECT COUNT(*) FROM transaksi WHERE status!='Sudah Diambil'")} Order"
        )

        heading("Rincian Pengeluaran")

        val c = db.readableDatabase.rawQuery(
            "SELECT nama,jumlah FROM pengeluaran ORDER BY id DESC",
            null
        )

        while (c.moveToNext()) {
            val item = makeCard()
            addLabel(item, c.getString(0), 15f, green, true)
            addLabel(item, rupiah(c.getDouble(1)))
            content.addView(item)
            content.addView(gap())
        }
        c.close()
    }
}
