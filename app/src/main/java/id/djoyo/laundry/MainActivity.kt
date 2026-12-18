package id.djoyo.laundry

import android.app.Activity
import android.os.Bundle
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.*
import java.text.NumberFormat
import java.util.Locale

class Store(context: android.content.Context) :
    SQLiteOpenHelper(context, "djoyo.db", null, 2) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE transaksi (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                pelanggan TEXT,
                layanan TEXT,
                berat REAL,
                harga INTEGER,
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
                keterangan TEXT,
                jumlah INTEGER,
                tanggal TEXT
            )
        """)
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        if (oldVersion < 2) {
            try {
                db.execSQL(
                    "ALTER TABLE transaksi ADD COLUMN status TEXT DEFAULT 'Diterima'"
                )
            } catch (_: Exception) {
            }

            db.execSQL("""
                CREATE TABLE IF NOT EXISTS stok (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    nama TEXT,
                    jumlah REAL,
                    satuan TEXT
                )
            """)

            db.execSQL("""
                CREATE TABLE IF NOT EXISTS pengeluaran (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    keterangan TEXT,
                    jumlah INTEGER,
                    tanggal TEXT
                )
            """)
        }
    }
}

class MainActivity : Activity() {

    private lateinit var store: Store
    private lateinit var layout: LinearLayout
    private lateinit var konten: LinearLayout

    private val hijau = 0xFF08473A.toInt()
    private val abu = 0xFFF5F5F5.toInt()

    private fun rupiah(nilai: Long): String {
        return NumberFormat.getCurrencyInstance(
            Locale("id", "ID")
        ).format(nilai)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        store = Store(this)
        tampilkanDashboard()
    }

    private fun teks(
        tulisan: String,
        ukuran: Float = 16f,
        bold: Boolean = false
    ): TextView {
        return TextView(this).apply {
            text = tulisan
            textSize = ukuran
            setTextColor(0xFF222222.toInt())
            if (bold) setTypeface(null, Typeface.BOLD)
            setPadding(8, 12, 8, 12)
        }
    }

    private fun tombol(
        tulisan: String,
        aksi: () -> Unit
    ): Button {
        return Button(this).apply {
            text = tulisan
            setTextColor(-1)
            setBackgroundColor(hijau)
            setOnClickListener { aksi() }
        }
    }

    private fun input(
        hintText: String,
        angka: Boolean = false
    ): EditText {
        return EditText(this).apply {
            hint = hintText
            if (angka) inputType = 8194
            setPadding(12, 8, 12, 8)
        }
    }

    private fun halaman(judul: String) {
        layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 16, 16, 16)
            setBackgroundColor(abu)
        }

        val scroll = ScrollView(this)
        val isi = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        isi.addView(teks("DJOYO LAUNDRY", 25f, true))
        isi.addView(teks(judul, 20f, true))

        val menu = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        menu.addView(tombol("🏠 DASHBOARD") {
            tampilkanDashboard()
        })
        menu.addView(tombol("➕ TRANSAKSI BARU") {
            tampilkanFormTransaksi()
        })
        menu.addView(tombol("👥 DATA PELANGGAN") {
            tampilkanPelanggan()
        })
        menu.addView(tombol("🧺 STATUS CUCIAN") {
            tampilkanStatus()
        })
        menu.addView(tombol("📦 STOK BAHAN") {
            tampilkanStok()
        })
        menu.addView(tombol("💰 PENGELUARAN") {
            tampilkanPengeluaran()
        })
        menu.addView(tombol("📊 LAPORAN") {
            tampilkanLaporan()
        })

        isi.addView(menu)
        isi.addView(View(this).apply {
            minimumHeight = 15
        })

        konten = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        isi.addView(konten)
        scroll.addView(isi)
        layout.addView(scroll)
        setContentView(layout)
    }

    private fun totalKolom(sql: String): Long {
        val c = store.readableDatabase.rawQuery(sql, null)
        val hasil = if (c.moveToFirst()) c.getLong(0) else 0L
        c.close()
        return hasil
    }

    private fun tampilkanDashboard() {
        halaman("DASHBOARD")

        val omzet = totalKolom(
            "SELECT COALESCE(SUM(harga),0) FROM transaksi"
        )

        val jumlah = totalKolom(
            "SELECT COUNT(*) FROM transaksi"
        )

        val pengeluaran = totalKolom(
            "SELECT COALESCE(SUM(jumlah),0) FROM pengeluaran"
        )

        konten.addView(teks("OMZET KESELURUHAN", 16f, true))
        konten.addView(teks(rupiah(omzet), 24f, true))
        konten.addView(teks("Jumlah transaksi: $jumlah"))
        konten.addView(teks("Total pengeluaran: ${rupiah(pengeluaran)}"))
        konten.addView(teks(
            "Estimasi laba: ${rupiah(omzet - pengeluaran)}",
            20f,
            true
        ))

        konten.addView(teks("Selamat bekerja di Djoyo Laundry!"))
    }

    private fun tampilkanFormTransaksi() {
        halaman("TRANSAKSI BARU")

        val nama = input("Nama pelanggan")
        val berat = input("Berat cucian (kg)", true)
        val harga = input("Total harga (Rp)", true)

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

        val simpan = tombol("SIMPAN TRANSAKSI") {
            val kg = berat.text.toString()
                .replace(",", ".").toDoubleOrNull()
            val biaya = harga.text.toString().toLongOrNull()
            val pelanggan = nama.text.toString().trim()

            if (pelanggan.isEmpty() || kg == null ||
                kg <= 0 || biaya == null || biaya <= 0
            ) {
                Toast.makeText(
                    this,
                    "Lengkapi data transaksi dengan benar",
                    Toast.LENGTH_SHORT
                ).show()
                return@tombol
            }

            val data = ContentValues().apply {
                put("pelanggan", pelanggan)
                put("layanan", layanan.selectedItem.toString())
                put("berat", kg)
                put("harga", biaya)
                put("tanggal", System.currentTimeMillis().toString())
                put("status", "Diterima")
            }

            val id = store.writableDatabase.insert(
                "transaksi", null, data
            )

            if (id != -1L) {
                Toast.makeText(
                    this,
                    "Transaksi berhasil disimpan",
                    Toast.LENGTH_SHORT
                ).show()
                tampilkanDashboard()
            } else {
                Toast.makeText(
                    this,
                    "Transaksi gagal disimpan",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        konten.addView(teks("Nama pelanggan"))
        konten.addView(nama)
        konten.addView(teks("Jenis layanan"))
        konten.addView(layanan)
        konten.addView(teks("Berat cucian"))
        konten.addView(berat)
        konten.addView(teks("Total harga"))
        konten.addView(harga)
        konten.addView(simpan)
    }

    private fun tampilkanPelanggan() {
        halaman("DATA PELANGGAN")

        val c = store.readableDatabase.rawQuery(
            """
            SELECT pelanggan, COUNT(*), SUM(harga)
            FROM transaksi
            GROUP BY pelanggan
            ORDER BY pelanggan
            """.trimIndent(), null
        )

        if (c.count == 0) {
            konten.addView(teks("Belum ada data pelanggan."))
        }

        while (c.moveToNext()) {
            konten.addView(teks(
                "Nama: ${c.getString(0)}\n" +
                "Transaksi: ${c.getInt(1)} kali\n" +
                "Total belanja: ${rupiah(c.getLong(2))}"
            ))
        }

        c.close()
    }

    private fun tampilkanStatus() {
        halaman("STATUS CUCIAN")

        val c = store.readableDatabase.rawQuery(
            "SELECT id, pelanggan, status FROM transaksi ORDER BY id DESC",
            null
        )

        if (c.count == 0) {
            konten.addView(teks("Belum ada cucian."))
        }

        while (c.moveToNext()) {
            val id = c.getInt(0)
            val nama = c.getString(1)
            val status = c.getString(2) ?: "Diterima"

            val bagian = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(8, 12, 8, 12)
            }

            bagian.addView(teks("No. $id - $nama", 17f, true))

            val pilihan = Spinner(this)
            val daftarStatus = listOf(
                "Diterima",
                "Dicuci",
                "Dikeringkan",
                "Disetrika",
                "Selesai",
                "Sudah Diambil"
            )

            pilihan.adapter = ArrayAdapter(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                daftarStatus
            )

            pilihan.setSelection(
                daftarStatus.indexOf(status).coerceAtLeast(0)
            )

            bagian.addView(pilihan)

            bagian.addView(tombol("SIMPAN STATUS") {
                val data = ContentValues().apply {
                    put("status", pilihan.selectedItem.toString())
                }

                store.writableDatabase.update(
                    "transaksi",
                    data,
                    "id=?",
                    arrayOf(id.toString())
                )

                Toast.makeText(
                    this,
                    "Status diperbarui",
                    Toast.LENGTH_SHORT
                ).show()

                tampilkanStatus()
            })

            konten.addView(bagian)
        }

        c.close()
    }

    private fun tampilkanStok() {
        halaman("STOK DETERJEN DAN PARFUM")

        val nama = input("Nama bahan")
        val jumlah = input("Jumlah stok", true)
        val satuan = input("Satuan (liter, kg, botol, dll)")

        konten.addView(nama)
        konten.addView(jumlah)
        konten.addView(satuan)

        konten.addView(tombol("TAMBAH STOK") {
            val n = nama.text.toString().trim()
            val j = jumlah.text.toString()
                .replace(",", ".").toDoubleOrNull()
            val s = satuan.text.toString().trim()

            if (n.isEmpty() || j == null || j <= 0 || s.isEmpty()) {
                Toast.makeText(
                    this, "Lengkapi data stok",
                    Toast.LENGTH_SHORT
                ).show()
                return@tombol
            }

            val data = ContentValues().apply {
                put("nama", n)
                put("jumlah", j)
                put("satuan", s)
            }

            store.writableDatabase.insert("stok", null, data)
            Toast.makeText(
                this, "Stok ditambahkan",
                Toast.LENGTH_SHORT
            ).show()
            tampilkanStok()
        })

        val c = store.readableDatabase.rawQuery(
            "SELECT id,nama,jumlah,satuan FROM stok ORDER BY nama",
            null
        )

        konten.addView(teks("DAFTAR STOK", 18f, true))

        if (c.count == 0) {
            konten.addView(teks("Belum ada stok bahan."))
        }

        while (c.moveToNext()) {
            val id = c.getInt(0)
            val n = c.getString(1)
            val j = c.getDouble(2)
            val s = c.getString(3)

            konten.addView(teks(
                "$n\nStok: $j $s"
            ))

            konten.addView(tombol("HAPUS STOK: $n") {
                store.writableDatabase.delete(
                    "stok", "id=?",
                    arrayOf(id.toString())
                )
                tampilkanStok()
            })
        }

        c.close()
    }

    private fun tampilkanPengeluaran() {
        halaman("PENGELUARAN OPERASIONAL")

        val keterangan = input(
            "Contoh: listrik, air, deterjen"
        )
        val jumlah = input("Nominal pengeluaran (Rp)", true)

        konten.addView(keterangan)
        konten.addView(jumlah)

        konten.addView(tombol("SIMPAN PENGELUARAN") {
            val k = keterangan.text.toString().trim()
            val j = jumlah.text.toString().toLongOrNull()

            if (k.isEmpty() || j == null || j <= 0) {
                Toast.makeText(
                    this, "Lengkapi pengeluaran",
                    Toast.LENGTH_SHORT
                ).show()
                return@tombol
            }

            val data = ContentValues().apply {
                put("keterangan", k)
                put("jumlah", j)
                put("tanggal", System.currentTimeMillis().toString())
            }

            store.writableDatabase.insert(
                "pengeluaran", null, data
            )

            Toast.makeText(
                this, "Pengeluaran disimpan",
                Toast.LENGTH_SHORT
            ).show()

            tampilkanPengeluaran()
        })

        val c = store.readableDatabase.rawQuery(
            "SELECT keterangan,jumlah FROM pengeluaran ORDER BY id DESC",
            null
        )

        konten.addView(teks("RIWAYAT PENGELUARAN", 18f, true))

        while (c.moveToNext()) {
            konten.addView(teks(
                "${c.getString(0)}: ${rupiah(c.getLong(1))}"
            ))
        }

        c.close()
    }

    private fun tampilkanLaporan() {
        halaman("LAPORAN KEUANGAN")

        val omzet = totalKolom(
            "SELECT COALESCE(SUM(harga),0) FROM transaksi"
        )

        val pengeluaran = totalKolom(
            "SELECT COALESCE(SUM(jumlah),0) FROM pengeluaran"
        )

        val jumlahTransaksi = totalKolom(
            "SELECT COUNT(*) FROM transaksi"
        )

        konten.addView(teks("Total transaksi: $jumlahTransaksi"))
        konten.addView(teks("Total omzet: ${rupiah(omzet)}", 20f, true))
        konten.addView(teks(
            "Total pengeluaran: ${rupiah(pengeluaran)}"
        ))
        konten.addView(teks(
            "Estimasi laba: ${rupiah(omzet - pengeluaran)}",
            22f,
            true
        ))

        konten.addView(teks(
            "Catatan: laba di atas merupakan omzet dikurangi " +
            "pengeluaran yang dicatat."
        ))
    }
}
