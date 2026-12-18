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
    SQLiteOpenHelper(context, "djoyo.db", null, 2) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE transaksi (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                pelanggan TEXT,
                layanan TEXT,
                berat REAL,
                harga REAL,
                tanggal TEXT,
                status TEXT DEFAULT 'Diterima'
            )
        """)
        db.execSQL("""
            CREATE TABLE stok (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nama TEXT,
                jumlah REAL,
                satuan TEXT
            )
        """)
        db.execSQL("""
            CREATE TABLE pengeluaran (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nama TEXT,
                jumlah REAL,
                tanggal TEXT
            )
        """)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE transaksi ADD COLUMN status TEXT DEFAULT 'Diterima'")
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

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun background(color: Int, radius: Int = 16): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    private fun text(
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

    private fun button(value: String, action: () -> Unit): Button {
        return Button(this).apply {
            text = value
            textSize = 13f
            isAllCaps = false
            setTextColor(white)
            background = background(green, 12)
            setPadding(dp(12), dp(5), dp(12), dp(5))
            setOnClickListener { action() }
        }
    }

    private fun card(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = background(white, 16)
            elevation = dp(2).toFloat()
        }
    }

    private fun space(size: Int = 12): View {
        return View(this).apply {
            layoutParams = LinearLayout.LayoutParams(1, dp(size))
        }
    }

    private fun addText(parent: LinearLayout, value: String,
                        size: Float = 14f, color: Int = dark,
                        bold: Boolean = false) {
        parent.addView(text(value, size, color, bold))
    }

    private fun addField(
        parent: LinearLayout,
        hint: String,
        number: Boolean = false
    ): EditText {
        val field = EditText(this)
        field.hint = hint
        field.textSize = 14f
        field.setSingleLine(true)
        field.setPadding(dp(12), dp(8), dp(12), dp(8))
        field.background = background(Color.parseColor("#F0F3F0"), 10)
        if (number) field.inputType = 8194
        parent.addView(field, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(52)
        ).apply { bottomMargin = dp(10) })
        return field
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
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor(BG))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(18))
            background = background(green, 0)
        }

        addText(header, "DJOYO LAUNDRY", 22f, white, true)
        addText(header, "Laundry Management System", 12f,
            Color.parseColor("#D7E6DD"))
        header.addView(space(14))
        addText(header, title, 18f, white, true)

        root.addView(header)

        val scroll = ScrollView(this)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(20))
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(
            -1, 0, 1f
        ))

        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(5), dp(8), dp(5), dp(8))
            setBackgroundColor(white)
        }

        val menus = listOf(
            "Home" to { showDashboard() },
            "Transaksi" to { showTransaction() },
            "Status" to { showStatus() },
            "Laporan" to { showReport() }
        )

        menus.forEach { item ->
            val b = TextView(this).apply {
                text = item.first
                textSize = 12f
                gravity = Gravity.CENTER
                setTextColor(green)
                setPadding(dp(8), dp(10), dp(8), dp(10))
                setTypeface(null, Typeface.BOLD)
                setOnClickListener { item.second() }
            }
            nav.addView(b, LinearLayout.LayoutParams(0, -2, 1f))
        }

        root.addView(nav)
        setContentView(root)
    }

    private fun heading(value: String) {
        content.addView(text(value, 17f, green, true))
        content.addView(space(10))
    }

    private fun infoCard(label: String, value: String) {
        val c = card()
        addText(c, label, 12f, Color.GRAY)
        c.addView(space(5))
        addText(c, value, 21f, green, true)
        content.addView(c)
        content.addView(space(10))
    }

    private fun menuButton(label: String, action: () -> Unit) {
        val b = button(label, action)
        content.addView(b, LinearLayout.LayoutParams(-1, dp(52)).apply {
            bottomMargin = dp(9)
        })
    }

    private fun showDashboard() {
        setup("Dashboard")
        heading("Ringkasan Usaha")

        infoCard("TOTAL OMZET", rupiah(
            total("SELECT COALESCE(SUM(harga),0) FROM transaksi")
        ))
        infoCard("TOTAL PESANAN", count(
            "SELECT COUNT(*) FROM transaksi"
        ).toString() + " Order")
        infoCard("CUCIAN BELUM DIAMBIL", count(
            "SELECT COUNT(*) FROM transaksi WHERE status != 'Sudah Diambil'"
        ).toString() + " Order")

        heading("Menu Utama")
        menuButton("＋  Transaksi Baru") { showTransaction() }
        menuButton("♙  Data Pelanggan") { showCustomers() }
        menuButton("▣  Status Cucian") { showStatus() }
        menuButton("▤  Stok Bahan") { showStock() }
        menuButton("▧  Pengeluaran") { showExpenses() }
        menuButton("▥  Laporan Keuangan") { showReport() }
    }

    private fun showTransaction() {
        setup("Transaksi Baru")
        heading("Input Pesanan")

        val customer = addField(content, "Nama pelanggan")
        val services = Spinner(this)
        val serviceList = listOf(
            "Cuci Kering", "Cuci Setrika",
            "Setrika Saja", "Express"
        )
        services.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, serviceList
        )
        content.addView(services, LinearLayout.LayoutParams(-1, dp(50)))
        content.addView(space())

        val weight = addField(content, "Berat cucian (kg)", true)
        val price = addField(content, "Total harga (Rp)", true)

        menuButton("SIMPAN TRANSAKSI") {
            val name = customer.text.toString().trim()
            val kg = weight.text.toString().toDoubleOrNull()
            val amount = price.text.toString().toDoubleOrNull()

            if (name.isEmpty() || kg == null || amount == null ||
                kg <= 0 || amount <= 0) {
                Toast.makeText(this, "Lengkapi data transaksi",
                    Toast.LENGTH_SHORT).show()
                return@menuButton
            }

            val values = ContentValues().apply {
                put("pelanggan", name)
                put("layanan", services.selectedItem.toString())
                put("berat", kg)
                put("harga", amount)
                put("tanggal", System.currentTimeMillis().toString())
                put("status", "Diterima")
            }

            db.writableDatabase.insert("transaksi", null, values)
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
            val item = card()
            addText(item, "No. ${c.getInt(0)} - ${c.getString(1)}",
                15f, green, true)
            addText(item, "${c.getString(2)} • ${c.getDouble(3)} kg")
            addText(item, rupiah(c.getDouble(4)), 14f, green, true)
            addText(item, "Status: ${c.getString(5)}", 12f, Color.GRAY)
            content.addView(item)
            content.addView(space(9))
        }
        c.close()
    }

    private fun showCustomers() {
        setup("Data Pelanggan")
        heading("Daftar Pelanggan")

        val c = db.readableDatabase.rawQuery(
            "SELECT pelanggan, COUNT(*) FROM transaksi GROUP BY pelanggan ORDER BY pelanggan",
            null
        )

        while (c.moveToNext()) {
            val item = card()
            addText(item, c.getString(0), 15f, green, true)
            addText(item, "Total pesanan: ${c.getInt(1)} kali")
            content.addView(item)
            content.addView(space())
        }
        c.close()
    }

    private fun showStatus() {
        setup("Status Cucian")
        heading("Pilih Pesanan")

        val c = db.readableDatabase.rawQuery(
            "SELECT id,pelanggan,layanan,status FROM transaksi ORDER BY id DESC",
            null
        )

        while (c.moveToNext()) {
            val id = c.getInt(0)
            val item = card()
            addText(item, "Pesanan #$id - ${c.getString(1)}",
                15f, green, true)
            addText(item, c.getString(2))
            addText(item, "Status: ${c.getString(3)}")
            item.addView(space(8))
            item.addView(button("UBAH STATUS") {
                val statuses = arrayOf(
                    "Diterima", "Dicuci", "Dikeringkan",
                    "Disetrika", "Selesai", "Sudah Diambil"
                )
                AlertDialog.Builder(this)
                    .setTitle("Status Pesanan #$id")
                    .setItems(statuses) { _, which ->
                        val values = ContentValues().apply {
                            put("status", statuses[which])
                        }
                        db.writableDatabase.update(
                            "transaksi", values, "id=?",
                            arrayOf(id.toString())
                        )
                        showStatus()
                    }.show()
            })
            content.addView(item)
            content.addView(space())
        }
        c.close()
    }

    private fun showStock() {
        setup("Stok Bahan")
        heading("Tambah Stok")

        val name = addField(content, "Nama bahan")
        val amount = addField(content, "Jumlah stok", true)
        val unit = addField(content, "Satuan (liter, kg, pcs)")

        menuButton("SIMPAN STOK") {
            val n = name.text.toString().trim()
            val a = amount.text.toString().toDoubleOrNull()
            val u = unit.text.toString().trim()

            if (n.isEmpty() || a == null || u.isEmpty() || a <= 0) {
                Toast.makeText(this, "Data stok belum lengkap",
                    Toast.LENGTH_SHORT).show()
                return@menuButton
            }

            val values = ContentValues().apply {
                put("nama", n)
                put("jumlah", a)
                put("satuan", u)
            }
            db.writableDatabase.insert("stok", null, values)
            showStock()
        }

        heading("Daftar Stok")
        val c = db.readableDatabase.rawQuery(
            "SELECT id,nama,jumlah,satuan FROM stok ORDER BY id DESC",
            null
        )
        while (c.moveToNext()) {
            val id = c.getInt(0)
            val item = card()
            addText(item, c.getString(1), 15f, green, true)
            addText(item, "${c.getDouble(2)} ${c.getString(3)}")
            item.addView(button("HAPUS") {
                db.writableDatabase.delete(
                    "stok", "id=?", arrayOf(id.toString())
                )
                showStock()
            })
            content.addView(item)
            content.addView(space())
        }
        c.close()
    }

    private fun showExpenses() {
        setup("Pengeluaran")
        heading("Catat Pengeluaran")

        val name = addField(content, "Nama pengeluaran")
        val amount = addField(content, "Nominal (Rp)", true)

        menuButton("SIMPAN PENGELUARAN") {
            val n = name.text.toString().trim()
            val a = amount.text.toString().toDoubleOrNull()
            if (n.isEmpty() || a == null || a <= 0) {
                Toast.makeText(this, "Periksa data pengeluaran",
                    Toast.LENGTH_SHORT).show()
                return@menuButton
            }

            val values = ContentValues().apply {
                put("nama", n)
                put("jumlah", a)
                put("tanggal", System.currentTimeMillis().toString())
            }
            db.writableDatabase.insert("pengeluaran", null, values)
            showExpenses()
        }

        heading("Riwayat Pengeluaran")
        val c = db.readableDatabase.rawQuery(
            "SELECT nama,jumlah FROM pengeluaran ORDER BY id DESC",
            null
        )
        while (c.moveToNext()) {
            val item = card()
            addText(item, c.getString(0), 15f, green, true)
            addText(item, rupiah(c.getDouble(1)))
            content.addView(item)
            content.addView(space())
        }
        c.close()
    }

    private fun showReport() {
        setup("Laporan Keuangan")
        heading("Ringkasan Keuangan")

        val omzet = total(
            "SELECT COALESCE(SUM(harga),0) FROM transaksi"
        )
        val expense = total(
            "SELECT COALESCE(SUM(jumlah),0) FROM pengeluaran"
        )
        val profit = omzet - expense

        infoCard("TOTAL OMZET", rupiah(omzet))
        infoCard("TOTAL PENGELUARAN", rupiah(expense))
        infoCard("SISA OMZET SETELAH PENGELUARAN", rupiah(profit))

        val note = card()
        addText(note, "Catatan Laporan", 15f, green, true)
        addText(note,
            "Perhitungan ini merupakan omzet dikurangi pengeluaran yang sudah dicatat. Biaya bahan per kilogram dan biaya operasional yang belum dimasukkan belum dihitung.")
        content.addView(note)
    }

    override fun onDestroy() {
        super.onDestroy()
        db.close()
    }
}
