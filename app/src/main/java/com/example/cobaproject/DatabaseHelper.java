package com.example.cobaproject;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "db_kegiatan.db";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_NAME = "kegiatan";
    public static final String COL_ID = "id";
    public static final String COL_TANGGAL = "tanggal";
    public static final String COL_NAMA = "nama_kegiatan";
    public static final String COL_JENIS = "jenis";
    public static final String COL_LOKASI = "lokasi";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTable = "CREATE TABLE " + TABLE_NAME + " (" +
                COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_TANGGAL + " TEXT, " +
                COL_NAMA + " TEXT, " +
                COL_JENIS + " TEXT, " +
                COL_LOKASI + " TEXT)";
        db.execSQL(createTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_NAME);
        onCreate(db);
    }

    // Create: menambah data ke SQLite
    boolean insertData(String tanggal, String nama, String jenis, String lokasi) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_TANGGAL, tanggal);
        values.put(COL_NAMA, nama);
        values.put(COL_JENIS, jenis);
        values.put(COL_LOKASI, lokasi);

        long result = db.insert(TABLE_NAME, null, values);
        return result != -1;
    }

    // Read: mengambil semua data dari SQLite
    public Cursor getAllData() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM " + TABLE_NAME, null);
    }

    // Update: memperbarui data berdasarkan id di SQLite
    public boolean updateData(int id, String tanggal, String nama, String jenis, String lokasi) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_TANGGAL, tanggal);
        values.put(COL_NAMA, nama);
        values.put(COL_JENIS, jenis);
        values.put(COL_LOKASI, lokasi);

        int rowsAffected = db.update(
                TABLE_NAME,
                values,
                COL_ID + " = ?",
                new String[]{String.valueOf(id)}
        );
        return rowsAffected > 0;
    }

    // Delete per ID: menghapus satu baris data berdasarkan id
    public boolean deleteDataById(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        int rowsDeleted = db.delete(
                TABLE_NAME,
                COL_ID + " = ?",
                new String[]{String.valueOf(id)}
        );
        return rowsDeleted > 0;
    }

    // Delete: menghapus semua data di SQLite
    public void deleteAllData() {
        SQLiteDatabase db = this.getWritableDatabase();
        db.execSQL("DELETE FROM " + TABLE_NAME);
    }
}