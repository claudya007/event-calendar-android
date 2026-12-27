package com.example.cobaproject;

import android.content.DialogInterface;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

public class DetailActivity extends AppCompatActivity {

    TextView tvHasilDetail;
    Button btnHapus, btnKembali;
    DatabaseHelper dbHelper;

    private static class KegiatanItem {
        int id;
        String tanggal;
        String nama;
        String jenis;
        String lokasi;

        KegiatanItem(int id, String tanggal, String nama, String jenis, String lokasi) {
            this.id = id;
            this.tanggal = tanggal;
            this.nama = nama;
            this.jenis = jenis;
            this.lokasi = lokasi;
        }
    }

    private final List<KegiatanItem> daftarItem = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail);

        tvHasilDetail = findViewById(R.id.tvHasilDetail);
        btnHapus = findViewById(R.id.btnHapus);
        btnKembali = findViewById(R.id.btnKembali);
        dbHelper = new DatabaseHelper(this);

        tampilkanData();

        // Klik daftar untuk mengedit atau menghapus item tertentu
        tvHasilDetail.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!daftarItem.isEmpty()) {
                    tampilkanDialogPilihItem();
                }
            }
        });

        // Hapus semua data
        btnHapus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dbHelper.deleteAllData();
                tampilkanData();
                Toast.makeText(DetailActivity.this, "Semua jadwal berhasil dihapus", Toast.LENGTH_SHORT).show();
            }
        });

        // Kembali ke halaman sebelumnya
        btnKembali.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    private void tampilkanData() {
        daftarItem.clear();
        Cursor cursor = dbHelper.getAllData();

        if (cursor == null || cursor.getCount() == 0) {
            tvHasilDetail.setText("Belum ada jadwal kegiatan yang tersimpan di database.");
            if (cursor != null) {
                cursor.close();
            }
            return;
        }

        StringBuilder sb = new StringBuilder();
        while (cursor.moveToNext()) {
            int id = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_ID));
            String tanggal = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_TANGGAL));
            String nama = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_NAMA));
            String jenis = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_JENIS));
            String lokasi = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_LOKASI));

            daftarItem.add(new KegiatanItem(id, tanggal, nama, jenis, lokasi));

            sb.append("[ID: ").append(id).append("] Tanggal: ").append(tanggal)
                    .append("\nKegiatan: ").append(nama).append(" (").append(jenis).append(")")
                    .append("\nLokasi: ").append(lokasi)
                    .append("\n----------------------------------\n\n");
        }
        cursor.close();

        sb.append("Ketuk daftar di atas untuk Edit atau Hapus jadwal.");
        tvHasilDetail.setText(sb.toString());
    }

    private void tampilkanDialogPilihItem() {
        String[] pilihan = new String[daftarItem.size()];
        for (int i = 0; i < daftarItem.size(); i++) {
            KegiatanItem item = daftarItem.get(i);
            pilihan[i] = "[ID " + item.id + "] " + item.nama + " (" + item.tanggal + ")";
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Pilih Jadwal");
        builder.setItems(pilihan, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                tampilkanDialogAksi(daftarItem.get(which));
            }
        });
        builder.show();
    }

    private void tampilkanDialogAksi(final KegiatanItem item) {
        String[] aksi = {"Edit Jadwal", "Hapus Jadwal Ini"};
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("ID " + item.id + " - " + item.nama);
        builder.setItems(aksi, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                if (which == 0) {
                    tampilkanDialogEdit(item);
                } else {
                    boolean terhapus = dbHelper.deleteDataById(item.id);
                    if (terhapus) {
                        Toast.makeText(DetailActivity.this, "Jadwal berhasil dihapus", Toast.LENGTH_SHORT).show();
                        tampilkanData();
                    } else {
                        Toast.makeText(DetailActivity.this, "Gagal menghapus jadwal", Toast.LENGTH_SHORT).show();
                    }
                }
            }
        });
        builder.show();
    }

    private void tampilkanDialogEdit(final KegiatanItem item) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad, pad, pad);

        final EditText etTanggal = new EditText(this);
        etTanggal.setHint("Tanggal (cth: 28/11/2026)");
        etTanggal.setText(item.tanggal);
        layout.addView(etTanggal);

        final EditText etNama = new EditText(this);
        etNama.setHint("Nama kegiatan");
        etNama.setText(item.nama);
        layout.addView(etNama);

        final Spinner spJenis = new Spinner(this);
        String[] jenisArr = {"Kuliah", "Tugas", "Ujian", "Rapat", "Pribadi"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, jenisArr);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spJenis.setAdapter(adapter);
        for (int i = 0; i < jenisArr.length; i++) {
            if (jenisArr[i].equalsIgnoreCase(item.jenis)) {
                spJenis.setSelection(i);
                break;
            }
        }
        layout.addView(spJenis);

        final EditText etLokasi = new EditText(this);
        etLokasi.setHint("Lokasi");
        etLokasi.setText(item.lokasi);
        layout.addView(etLokasi);

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Edit Jadwal (ID: " + item.id + ")");
        builder.setView(layout);
        builder.setPositiveButton("Simpan", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                String tglBaru = etTanggal.getText().toString().trim();
                String namaBaru = etNama.getText().toString().trim();
                String jenisBaru = spJenis.getSelectedItem().toString();
                String lokasiBaru = etLokasi.getText().toString().trim();

                if (namaBaru.isEmpty()) {
                    Toast.makeText(DetailActivity.this, "Nama kegiatan tidak boleh kosong", Toast.LENGTH_SHORT).show();
                    return;
                }

                boolean terupdate = dbHelper.updateData(item.id, tglBaru, namaBaru, jenisBaru, lokasiBaru);
                if (terupdate) {
                    Toast.makeText(DetailActivity.this, "Jadwal berhasil diperbarui", Toast.LENGTH_SHORT).show();
                    tampilkanData();
                } else {
                    Toast.makeText(DetailActivity.this, "Gagal memperbarui jadwal", Toast.LENGTH_SHORT).show();
                }
            }
        });
        builder.setNegativeButton("Batal", null);
        builder.show();
    }
}