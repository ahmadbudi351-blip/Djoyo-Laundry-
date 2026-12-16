
package id.djoyo.laundry

import android.app.Activity
import android.os.Bundle
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.Typeface
import android.view.Gravity
import android.widget.*
import java.text.NumberFormat
import java.util.Locale

class Store(context: android.content.Context) :
    SQLiteOpenHelper(context, "djoyo.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE transaksi (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                pelanggan TEXT,
                layanan TEXT,
                berat REAL,
                harga INTEGER,
                tanggal TEXT
            )
        """)
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {}
}

class MainActivity : Activity() {

    private lateinit var store: Store
    private lateinit var daftar: TextView
    private lateinit var omzet: TextView
    private lateinit var pelanggan: EditText
    private lateinit var berat: EditText
    private lateinit var harga: EditText

    private fun rupiah(nilai: Long): String {
        return NumberFormat.getCurrencyInstance(
            Locale("id", "ID")
        ).format(nilai)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        store = Store(this)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
            setBackgroundColor(0xFFF5F5F5.toInt())
        }

        val scroll = ScrollView(this)
        val judul = TextView(this).apply {
            text = "DJOYO LAUNDRY"
            textSize = 26f
            setTypeface(null, Typeface.BOLD)
            setTextColor(0xFF08473A.toInt())
            gravity = Gravity.CENTER
        }

        val subjudul = TextView(this).apply {
            text = "Aplikasi Kasir Laundry Offline"
            textSize = 14f
            gravity = Gravity.CENTER
        }

        omzet = TextView(this).apply {
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setTextColor(0xFF08473A.toInt())
            setPadding(0, 25, 0, 25)
        }

        pelanggan = EditText(this).apply {
            hint = "Nama pelanggan"
            singleLine = true
        }

        berat = EditText(this).apply {
            hint = "Berat cucian (kg)"
            inputType = 8194
        }

        harga = EditText(this).apply {
            hint = "Total harga (Rp)"
            inputType = 2
        }

        val layanan = Spinner(this)
        layanan.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            listOf(
                "Cuci Kering",
                "Cuci Setrika",
                "Setrika Saja",
                "Express"
            )
        )

        val simpan = Button(this).apply {
            text = "SIMPAN TRANSAKSI"
            setBackgroundColor(0xFF08473A.toInt())
            setTextColor(-1)
        }

        daftar = TextView(this).apply {
            textSize = 15f
            setTextColor(0xFF222222.toInt())
            setPadding(0, 20, 0, 20)
        }

        layout.addView(judul)
        layout.addView(subjudul)
        layout.addView(omzet)
        layout.addView(pelanggan)
        layout.addView(berat)
        layout.addView(harga)
        layout.addView(layanan)
        layout.addView(simpan)
        layout.addView(daftar)

        scroll.addView(layout)
        setContentView(scroll)

        simpan.setOnClickListener {
            simpanTransaksi(layanan.selectedItem.toString())
        }

        tampilkanTransaksi()
    }

    private fun simpanTransaksi(layanan: String) {
        val nama = pelanggan.text.toString().trim()
        val kg = berat.text.toString()
            .replace(",", ".").toDoubleOrNull()
        val biaya = harga.text.toString().toLongOrNull()

        if (nama.isEmpty() || kg == null || kg <= 0 ||
            biaya == null || biaya <= 0) {
            Toast.makeText(
                this,
                "Lengkapi data transaksi dengan benar",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val data = ContentValues().apply {
            put("pelanggan", nama)
            put("layanan", layanan)
            put("berat", kg)
            put("harga", biaya)
            put("tanggal", System.currentTimeMillis().toString())
        }

        store.writableDatabase.insert(
            "transaksi", null, data
        )

        pelanggan.text.clear()
        berat.text.clear()
        harga.text.clear()

        Toast.makeText(
            this,
            "Transaksi berhasil disimpan",
            Toast.LENGTH_SHORT
        ).show()

        tampilkanTransaksi()
    }

    private fun tampilkanTransaksi() {
        val db = store.readableDatabase

        val cursor = db.rawQuery(
            "SELECT * FROM transaksi ORDER BY id DESC",
            null
        )

        val totalCursor = db.rawQuery(
            "SELECT COALESCE(SUM(harga),0) FROM transaksi",
            null
        )

        var total = 0L
        if (totalCursor.moveToFirst()) {
            total = totalCursor.getLong(0)
        }
        totalCursor.close()

        omzet.text = "TOTAL OMZET\n${rupiah(total)}"

        val hasil = StringBuilder()
        hasil.append("RIWAYAT TRANSAKSI\n\n")

        if (cursor.count == 0) {
            hasil.append("Belum ada transaksi.")
        }

        while (cursor.moveToNext()) {
            hasil.append("No. ${cursor.getInt(0)}\n")
            hasil.append("Pelanggan: ${cursor.getString(1)}\n")
            hasil.append("Layanan: ${cursor.getString(2)}\n")
            hasil.append("Berat: ${cursor.getDouble(3)} kg\n")
            hasil.append("Harga: ${rupiah(cursor.getLong(4))}\n")
            hasil.append("-------------------------\n")
        }

        cursor.close()
        daftar.text = hasil.toString()
    }
}
