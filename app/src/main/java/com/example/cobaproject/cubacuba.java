package com.example.cobaproject;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CalendarView;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class cubacuba extends AppCompatActivity {

    private static final String QUOTE_API_URL =
            "https://dummyjson.com/quotes/random";

    private static final int LOCATION_PERMISSION_REQUEST_CODE = 100;

    private static final long LOCATION_TIMEOUT = 20000;

    EditText etKegiatan, etLokasi;
    Spinner spJenis;
    Button btnTambah, btnLokasi, btnRefreshQuote;
    CalendarView calendarView;
    TextView tvTanggalTerpilih, tvQuote, tvAuthor;
    Switch switchTheme;

    private String tanggalTerpilih = "";

    private ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private LocationManager locationManager;
    private LocationListener locationListener;

    private final Handler locationHandler =
            new Handler(Looper.getMainLooper());

    private Runnable locationTimeoutRunnable;

    private boolean sedangMencariLokasi = false;

    DatabaseHelper dbHelper;

    // =====================================================
    // ON CREATE
    // =====================================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        SharedPreferences themePrefs =
                getSharedPreferences("ThemePrefs", MODE_PRIVATE);

        boolean isDarkMode =
                themePrefs.getBoolean("IS_DARK_MODE", false);

        AppCompatDelegate.setDefaultNightMode(
                isDarkMode
                        ? AppCompatDelegate.MODE_NIGHT_YES
                        : AppCompatDelegate.MODE_NIGHT_NO
        );

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_cubacuba);

        dbHelper = new DatabaseHelper(this);

        locationManager =
                (LocationManager) getSystemService(
                        Context.LOCATION_SERVICE
                );

        // Inisialisasi komponen

        etKegiatan = findViewById(R.id.etKegiatan);
        etLokasi = findViewById(R.id.etLokasi);

        spJenis = findViewById(R.id.spJenis);

        btnTambah = findViewById(R.id.btnTambah);
        btnLokasi = findViewById(R.id.btnLokasi);
        btnRefreshQuote = findViewById(R.id.btnRefreshQuote);

        calendarView = findViewById(R.id.calendarView);

        tvTanggalTerpilih =
                findViewById(R.id.tvTanggalTerpilih);

        tvQuote = findViewById(R.id.tvQuote);
        tvAuthor = findViewById(R.id.tvAuthor);

        switchTheme = findViewById(R.id.switchTheme);

        setupTheme(themePrefs, isDarkMode);

        setupCalendar();

        setupSpinner();

        setupQuote();

        setupLokasi();

        setupTambahJadwal();
    }

    // =====================================================
    // DARK MODE
    // =====================================================

    private void setupTheme(
            SharedPreferences themePrefs,
            boolean isDarkMode
    ) {

        if (switchTheme == null) {
            return;
        }

        switchTheme.setChecked(isDarkMode);

        switchTheme.setOnCheckedChangeListener(
                (buttonView, isChecked) -> {

                    themePrefs.edit()
                            .putBoolean(
                                    "IS_DARK_MODE",
                                    isChecked
                            )
                            .apply();

                    AppCompatDelegate.setDefaultNightMode(
                            isChecked
                                    ? AppCompatDelegate.MODE_NIGHT_YES
                                    : AppCompatDelegate.MODE_NIGHT_NO
                    );
                }
        );
    }

    // =====================================================
    // KALENDER
    // =====================================================

    private void setupCalendar() {

        Calendar c = Calendar.getInstance();

        int tahun = c.get(Calendar.YEAR);
        int bulan = c.get(Calendar.MONTH) + 1;
        int hari = c.get(Calendar.DAY_OF_MONTH);

        tanggalTerpilih =
                hari + "/" + bulan + "/" + tahun;

        if (tvTanggalTerpilih != null) {

            tvTanggalTerpilih.setText(
                    "Tanggal Dipilih: " + tanggalTerpilih
            );
        }

        if (calendarView != null) {

            calendarView.setOnDateChangeListener(
                    (view, year, month, dayOfMonth) -> {

                        tanggalTerpilih =
                                dayOfMonth + "/" +
                                        (month + 1) + "/" +
                                        year;

                        if (tvTanggalTerpilih != null) {

                            tvTanggalTerpilih.setText(
                                    "Tanggal Dipilih: " +
                                            tanggalTerpilih
                            );
                        }
                    }
            );
        }
    }

    // =====================================================
    // SPINNER JENIS KEGIATAN
    // =====================================================

    private void setupSpinner() {

        String[] jenisKegiatan = {
                "Kuliah",
                "Tugas",
                "Ujian",
                "Rapat",
                "Pribadi"
        };

        if (spJenis != null) {

            ArrayAdapter<String> adapter =
                    new ArrayAdapter<>(
                            this,
                            android.R.layout.simple_spinner_item,
                            jenisKegiatan
                    );

            adapter.setDropDownViewResource(
                    android.R.layout.simple_spinner_dropdown_item
            );

            spJenis.setAdapter(adapter);
        }
    }

    // =====================================================
    // QUOTE
    // =====================================================

    private void setupQuote() {

        if (btnRefreshQuote != null) {

            btnRefreshQuote.setOnClickListener(
                    v -> fetchQuote()
            );
        }

        fetchQuote();
    }

    private void fetchQuote() {

        if (tvQuote == null) {
            return;
        }

        if (executor == null || executor.isShutdown()) {

            executor =
                    Executors.newSingleThreadExecutor();
        }

        if (btnRefreshQuote != null) {
            btnRefreshQuote.setEnabled(false);
        }

        tvQuote.setText("Memuat quote...");

        if (tvAuthor != null) {
            tvAuthor.setText("");
        }

        executor.execute(() -> {

            HttpURLConnection conn = null;

            try {

                URL url = new URL(QUOTE_API_URL);

                conn =
                        (HttpURLConnection) url.openConnection();

                conn.setRequestMethod("GET");

                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);

                int responseCode =
                        conn.getResponseCode();

                if (responseCode == HttpURLConnection.HTTP_OK) {

                    BufferedReader reader =
                            new BufferedReader(
                                    new InputStreamReader(
                                            conn.getInputStream()
                                    )
                            );

                    StringBuilder response =
                            new StringBuilder();

                    String line;

                    while ((line = reader.readLine()) != null) {

                        response.append(line);
                    }

                    reader.close();

                    JSONObject json =
                            new JSONObject(response.toString());

                    String quote =
                            json.getString("quote");

                    String author =
                            json.getString("author");

                    runOnUiThread(() -> {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        tvQuote.setText(
                                "\"" + quote + "\""
                        );

                        if (tvAuthor != null) {

                            tvAuthor.setText(
                                    "- " + author
                            );
                        }

                        if (btnRefreshQuote != null) {

                            btnRefreshQuote.setEnabled(true);
                        }
                    });

                } else {

                    showQuoteError(
                            "Gagal memuat quote. HTTP: " +
                                    responseCode
                    );
                }

            } catch (Exception e) {

                showQuoteError(
                        "Gagal terhubung ke internet."
                );

            } finally {

                if (conn != null) {
                    conn.disconnect();
                }
            }
        });
    }

    private void showQuoteError(String message) {

        runOnUiThread(() -> {

            if (isFinishing() || isDestroyed()) {
                return;
            }

            if (tvQuote != null) {
                tvQuote.setText(message);
            }

            if (tvAuthor != null) {
                tvAuthor.setText("");
            }

            if (btnRefreshQuote != null) {
                btnRefreshQuote.setEnabled(true);
            }
        });
    }

    // =====================================================
    // TOMBOL GPS
    // =====================================================

    private void setupLokasi() {

        if (btnLokasi != null) {

            btnLokasi.setOnClickListener(
                    v -> cekDanAmbilLokasi()
            );
        }
    }

    // =====================================================
    // CEK IZIN LOKASI
    // =====================================================

    private void cekDanAmbilLokasi() {

        boolean fineGranted =
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        boolean coarseGranted =
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        if (!fineGranted && !coarseGranted) {

            ActivityCompat.requestPermissions(
                    this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    LOCATION_PERMISSION_REQUEST_CODE
            );

            return;
        }

        prosesAmbilLokasi();
    }

    // =====================================================
    // PROSES AMBIL GPS
    // =====================================================

    private void prosesAmbilLokasi() {

        if (sedangMencariLokasi) {

            Toast.makeText(
                    this,
                    "Sedang mencari lokasi, tunggu sebentar...",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (locationManager == null) {

            Toast.makeText(
                    this,
                    "Layanan lokasi tidak tersedia!",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        boolean gpsAktif = false;
        boolean networkAktif = false;

        try {

            gpsAktif =
                    locationManager.isProviderEnabled(
                            LocationManager.GPS_PROVIDER
                    );

            networkAktif =
                    locationManager.isProviderEnabled(
                            LocationManager.NETWORK_PROVIDER
                    );

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Gagal memeriksa layanan lokasi",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (!gpsAktif && !networkAktif) {

            Toast.makeText(
                    this,
                    "Aktifkan lokasi perangkat terlebih dahulu!",
                    Toast.LENGTH_LONG
            ).show();

            Intent intent =
                    new Intent(
                            Settings.ACTION_LOCATION_SOURCE_SETTINGS
                    );

            startActivity(intent);

            return;
        }

        boolean fineGranted =
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        boolean coarseGranted =
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        if (!fineGranted && !coarseGranted) {

            cekDanAmbilLokasi();
            return;
        }

        // GPS memerlukan izin lokasi presisi.
        // Jika hanya lokasi perkiraan diizinkan,
        // gunakan NETWORK_PROVIDER.

        String provider = null;

        if (gpsAktif && fineGranted) {

            provider = LocationManager.GPS_PROVIDER;

        } else if (networkAktif) {

            provider = LocationManager.NETWORK_PROVIDER;
        }

        if (provider == null) {

            Toast.makeText(
                    this,
                    "Aktifkan lokasi presisi atau layanan lokasi jaringan.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        final String providerDipilih = provider;

        sedangMencariLokasi = true;

        if (btnLokasi != null) {
            btnLokasi.setEnabled(false);
        }

        Toast.makeText(
                this,
                "Sedang mencari lokasi GPS...",
                Toast.LENGTH_SHORT
        ).show();

        locationListener = new LocationListener() {

            @Override
            public void onLocationChanged(
                    @NonNull Location location
            ) {

                hentikanPencarianLokasi();

                tampilkanLokasi(location);
            }

            @Override
            public void onProviderDisabled(
                    @NonNull String provider
            ) {

                hentikanPencarianLokasi();

                Toast.makeText(
                        cubacuba.this,
                        "Layanan lokasi dinonaktifkan!",
                        Toast.LENGTH_SHORT
                ).show();
            }
        };

        try {

            locationManager.requestLocationUpdates(
                    providerDipilih,
                    1000,
                    0,
                    locationListener,
                    Looper.getMainLooper()
            );

            locationTimeoutRunnable = () -> {

                if (sedangMencariLokasi) {

                    hentikanPencarianLokasi();

                    Toast.makeText(
                            cubacuba.this,
                            "Lokasi belum ditemukan. Atur lokasi emulator lalu coba lagi.",
                            Toast.LENGTH_LONG
                    ).show();
                }
            };

            locationHandler.postDelayed(
                    locationTimeoutRunnable,
                    LOCATION_TIMEOUT
            );

        } catch (SecurityException e) {

            hentikanPencarianLokasi();

            Toast.makeText(
                    this,
                    "Izin lokasi tidak tersedia!",
                    Toast.LENGTH_SHORT
            ).show();

        } catch (IllegalArgumentException e) {

            hentikanPencarianLokasi();

            Toast.makeText(
                    this,
                    "Provider lokasi tidak tersedia!",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // =====================================================
    // HENTIKAN PENCARIAN GPS
    // =====================================================

    private void hentikanPencarianLokasi() {

        sedangMencariLokasi = false;

        if (locationTimeoutRunnable != null) {

            locationHandler.removeCallbacks(
                    locationTimeoutRunnable
            );

            locationTimeoutRunnable = null;
        }

        if (locationManager != null &&
                locationListener != null) {

            locationManager.removeUpdates(
                    locationListener
            );

            locationListener = null;
        }

        if (btnLokasi != null) {

            btnLokasi.setEnabled(true);
        }
    }

    // =====================================================
    // TAMPILKAN LOKASI
    // =====================================================

    private void tampilkanLokasi(Location location) {

        double latitude = location.getLatitude();
        double longitude = location.getLongitude();

        String koordinat =
                latitude + ", " + longitude;

        if (etLokasi != null) {

            etLokasi.setText(koordinat);
        }

        Toast.makeText(
                this,
                "Koordinat berhasil didapatkan!",
                Toast.LENGTH_SHORT
        ).show();

        // Mengubah koordinat menjadi nama tempat
        // dilakukan di background thread.

        executor.execute(() -> {

            try {

                Geocoder geocoder =
                        new Geocoder(
                                cubacuba.this,
                                Locale.getDefault()
                        );

                List<Address> addresses =
                        geocoder.getFromLocation(
                                latitude,
                                longitude,
                                1
                        );

                if (addresses != null &&
                        !addresses.isEmpty()) {

                    Address address = addresses.get(0);

                    String cityName =
                            address.getLocality();

                    String subLocality =
                            address.getSubLocality();

                    String namaTempat;

                    if (cityName != null) {

                        namaTempat =
                                subLocality != null
                                        ? subLocality + ", " + cityName
                                        : cityName;

                    } else {

                        namaTempat =
                                address.getAddressLine(0);
                    }

                    final String hasilLokasi = namaTempat;

                    runOnUiThread(() -> {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        if (etLokasi != null &&
                                hasilLokasi != null &&
                                !hasilLokasi.isEmpty()) {

                            // Jangan menimpa lokasi jika
                            // pengguna sudah mengedit kolom.

                            if (koordinat.equals(
                                    etLokasi.getText().toString()
                            )) {

                                etLokasi.setText(hasilLokasi);
                            }
                        }
                    });
                }

            } catch (Exception e) {

                // Jika Geocoder gagal,
                // koordinat tetap ditampilkan.

                e.printStackTrace();
            }
        });
    }

    // =====================================================
    // HASIL PERMISSION
    // =====================================================

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults
    ) {

        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults
        );

        if (requestCode ==
                LOCATION_PERMISSION_REQUEST_CODE) {

            boolean diberikan = false;

            for (int result : grantResults) {

                if (result ==
                        PackageManager.PERMISSION_GRANTED) {

                    diberikan = true;
                    break;
                }
            }

            if (diberikan) {

                prosesAmbilLokasi();

            } else {

                Toast.makeText(
                        this,
                        "Izin lokasi ditolak!",
                        Toast.LENGTH_SHORT
                ).show();
            }
        }
    }

    // =====================================================
    // SIMPAN JADWAL
    // =====================================================

    private void setupTambahJadwal() {

        if (btnTambah == null) {
            return;
        }

        btnTambah.setOnClickListener(v -> {

            String kegiatan =
                    etKegiatan != null
                            ? etKegiatan.getText().toString().trim()
                            : "";

            String jenis =
                    spJenis != null &&
                            spJenis.getSelectedItem() != null
                            ? spJenis.getSelectedItem().toString()
                            : "Pribadi";

            String lokasi =
                    etLokasi != null
                            ? etLokasi.getText().toString().trim()
                            : "";

            if (kegiatan.isEmpty()) {

                Toast.makeText(
                        this,
                        "Nama kegiatan belum diisi!",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            if (lokasi.isEmpty()) {

                lokasi = "Tidak ada lokasi";
            }

            boolean insertSuccess =
                    dbHelper.insertData(
                            tanggalTerpilih,
                            kegiatan,
                            jenis,
                            lokasi
                    );

            if (insertSuccess) {

                Toast.makeText(
                        this,
                        "Jadwal berhasil disimpan!",
                        Toast.LENGTH_SHORT
                ).show();

                Intent intent =
                        new Intent(
                                cubacuba.this,
                                DetailActivity.class
                        );

                startActivity(intent);

                if (etKegiatan != null) {
                    etKegiatan.setText("");
                }

                if (etLokasi != null) {
                    etLokasi.setText("");
                }

            } else {

                Toast.makeText(
                        this,
                        "Gagal menyimpan data ke database!",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }

    // =====================================================
    // LIFECYCLE
    // =====================================================

    @Override
    protected void onStop() {

        hentikanPencarianLokasi();

        super.onStop();
    }

    @Override
    protected void onDestroy() {

        hentikanPencarianLokasi();

        if (executor != null) {

            executor.shutdownNow();
        }

        super.onDestroy();
    }
}