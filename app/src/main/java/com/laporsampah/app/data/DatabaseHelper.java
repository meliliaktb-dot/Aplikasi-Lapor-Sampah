package com.laporsampah.app.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.laporsampah.app.util.Constants;
import com.laporsampah.app.util.DateUtil;
import com.laporsampah.app.util.SecurityUtil;

import java.util.ArrayList;
import java.util.List;

/** Basis data SQLite: tabel users, laporan, dan riwayat_status (sesuai Bab IV.5). */
public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "lapor_sampah.db";
    private static final int DB_VERSION = 1;

    private static DatabaseHelper instance;

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE users ("
                + "id_user INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "nama TEXT NOT NULL, "
                + "email TEXT NOT NULL UNIQUE, "
                + "password TEXT NOT NULL, "
                + "no_hp TEXT, "
                + "role TEXT NOT NULL DEFAULT 'masyarakat', "
                + "created_at TEXT NOT NULL)");

        db.execSQL("CREATE TABLE laporan ("
                + "id_laporan INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "id_user INTEGER NOT NULL, "
                + "judul TEXT NOT NULL, "
                + "deskripsi TEXT, "
                + "foto TEXT, "
                + "latitude REAL, "
                + "longitude REAL, "
                + "alamat TEXT, "
                + "status TEXT NOT NULL DEFAULT 'Menunggu', "
                + "created_at TEXT NOT NULL, "
                + "FOREIGN KEY (id_user) REFERENCES users(id_user))");

        db.execSQL("CREATE TABLE riwayat_status ("
                + "id_riwayat INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "id_laporan INTEGER NOT NULL, "
                + "id_admin INTEGER NOT NULL, "
                + "status TEXT NOT NULL, "
                + "catatan TEXT, "
                + "created_at TEXT NOT NULL, "
                + "FOREIGN KEY (id_laporan) REFERENCES laporan(id_laporan), "
                + "FOREIGN KEY (id_admin) REFERENCES users(id_user))");

        // Akun bawaan untuk uji coba
        insertUserRaw(db, "Administrator", "admin@laporsampah.com", "admin123",
                "081234567890", Constants.ROLE_ADMIN);
        insertUserRaw(db, "Warga Contoh", "warga@contoh.com", "warga123",
                "081298765432", Constants.ROLE_MASYARAKAT);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS riwayat_status");
        db.execSQL("DROP TABLE IF EXISTS laporan");
        db.execSQL("DROP TABLE IF EXISTS users");
        onCreate(db);
    }

    private static void insertUserRaw(SQLiteDatabase db, String nama, String email,
                                      String plainPassword, String noHp, String role) {
        ContentValues v = new ContentValues();
        v.put("nama", nama);
        v.put("email", email);
        v.put("password", SecurityUtil.hashPassword(plainPassword));
        v.put("no_hp", noHp);
        v.put("role", role);
        v.put("created_at", DateUtil.now());
        db.insert("users", null, v);
    }

    private static String str(Cursor c, String column) {
        int i = c.getColumnIndexOrThrow(column);
        return c.isNull(i) ? "" : c.getString(i);
    }

    // ------------------------------------------------------------------ USERS

    public long insertUser(String nama, String email, String passwordHash, String noHp, String role) {
        ContentValues v = new ContentValues();
        v.put("nama", nama);
        v.put("email", email);
        v.put("password", passwordHash);
        v.put("no_hp", noHp);
        v.put("role", role);
        v.put("created_at", DateUtil.now());
        return getWritableDatabase().insert("users", null, v);
    }

    private User cursorToUser(Cursor c) {
        User u = new User();
        u.idUser = c.getInt(c.getColumnIndexOrThrow("id_user"));
        u.nama = str(c, "nama");
        u.email = str(c, "email");
        u.passwordHash = str(c, "password");
        u.noHp = str(c, "no_hp");
        u.role = str(c, "role");
        u.createdAt = str(c, "created_at");
        return u;
    }

    private static final String USER_COLUMNS =
            "SELECT id_user, nama, email, password, no_hp, role, created_at FROM users ";

    public User getUserByEmail(String email) {
        try (Cursor c = getReadableDatabase().rawQuery(
                USER_COLUMNS + "WHERE email = ? COLLATE NOCASE", new String[]{email})) {
            if (c.moveToFirst()) return cursorToUser(c);
        }
        return null;
    }

    public User getUserById(int idUser) {
        try (Cursor c = getReadableDatabase().rawQuery(
                USER_COLUMNS + "WHERE id_user = ?", new String[]{String.valueOf(idUser)})) {
            if (c.moveToFirst()) return cursorToUser(c);
        }
        return null;
    }

    public boolean emailExists(String email) {
        return getUserByEmail(email) != null;
    }

    public boolean updateUserProfile(int idUser, String nama, String noHp) {
        ContentValues v = new ContentValues();
        v.put("nama", nama);
        v.put("no_hp", noHp);
        return getWritableDatabase().update("users", v, "id_user = ?",
                new String[]{String.valueOf(idUser)}) > 0;
    }

    public boolean updateUserPassword(int idUser, String passwordHash) {
        ContentValues v = new ContentValues();
        v.put("password", passwordHash);
        return getWritableDatabase().update("users", v, "id_user = ?",
                new String[]{String.valueOf(idUser)}) > 0;
    }

    // ---------------------------------------------------------------- LAPORAN

    public long insertLaporan(Laporan l) {
        ContentValues v = new ContentValues();
        v.put("id_user", l.idUser);
        v.put("judul", l.judul);
        v.put("deskripsi", l.deskripsi);
        v.put("foto", l.foto);
        v.put("latitude", l.latitude);
        v.put("longitude", l.longitude);
        v.put("alamat", l.alamat);
        v.put("status", Constants.STATUS_MENUNGGU);
        v.put("created_at", DateUtil.now());
        return getWritableDatabase().insert("laporan", null, v);
    }

    private static final String LAPORAN_SELECT =
            "SELECT l.id_laporan, l.id_user, l.judul, l.deskripsi, l.foto, l.latitude, "
                    + "l.longitude, l.alamat, l.status, l.created_at, u.nama AS nama_pelapor "
                    + "FROM laporan l JOIN users u ON u.id_user = l.id_user";

    private Laporan cursorToLaporan(Cursor c) {
        Laporan l = new Laporan();
        l.idLaporan = c.getInt(c.getColumnIndexOrThrow("id_laporan"));
        l.idUser = c.getInt(c.getColumnIndexOrThrow("id_user"));
        l.namaPelapor = str(c, "nama_pelapor");
        l.judul = str(c, "judul");
        l.deskripsi = str(c, "deskripsi");
        l.foto = str(c, "foto");
        l.latitude = c.getDouble(c.getColumnIndexOrThrow("latitude"));
        l.longitude = c.getDouble(c.getColumnIndexOrThrow("longitude"));
        l.alamat = str(c, "alamat");
        l.status = str(c, "status");
        l.createdAt = str(c, "created_at");
        return l;
    }

    /** idUser null = semua pengguna; status null/kosong = semua status. */
    public List<Laporan> getLaporanList(Integer idUser, String status) {
        StringBuilder sql = new StringBuilder(LAPORAN_SELECT);
        List<String> args = new ArrayList<>();
        boolean hasWhere = false;
        if (idUser != null) {
            sql.append(" WHERE l.id_user = ?");
            args.add(String.valueOf(idUser));
            hasWhere = true;
        }
        if (status != null && !status.isEmpty()) {
            sql.append(hasWhere ? " AND" : " WHERE").append(" l.status = ?");
            args.add(status);
        }
        sql.append(" ORDER BY l.id_laporan DESC");

        List<Laporan> result = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(sql.toString(), args.toArray(new String[0]))) {
            while (c.moveToNext()) {
                result.add(cursorToLaporan(c));
            }
        }
        return result;
    }

    /** Mengambil satu laporan lengkap dengan riwayat statusnya. */
    public Laporan getLaporanById(int idLaporan) {
        Laporan l = null;
        try (Cursor c = getReadableDatabase().rawQuery(
                LAPORAN_SELECT + " WHERE l.id_laporan = ?", new String[]{String.valueOf(idLaporan)})) {
            if (c.moveToFirst()) l = cursorToLaporan(c);
        }
        if (l == null) return null;

        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT r.id_riwayat, r.id_laporan, r.id_admin, r.status, r.catatan, r.created_at, "
                        + "u.nama AS nama_admin FROM riwayat_status r "
                        + "JOIN users u ON u.id_user = r.id_admin "
                        + "WHERE r.id_laporan = ? ORDER BY r.id_riwayat ASC",
                new String[]{String.valueOf(idLaporan)})) {
            while (c.moveToNext()) {
                RiwayatStatus r = new RiwayatStatus();
                r.idRiwayat = c.getInt(c.getColumnIndexOrThrow("id_riwayat"));
                r.idLaporan = c.getInt(c.getColumnIndexOrThrow("id_laporan"));
                r.idAdmin = c.getInt(c.getColumnIndexOrThrow("id_admin"));
                r.namaAdmin = str(c, "nama_admin");
                r.status = str(c, "status");
                r.catatan = str(c, "catatan");
                r.createdAt = str(c, "created_at");
                l.riwayat.add(r);
            }
        }
        return l;
    }

    /** Mengubah status laporan sekaligus mencatat riwayatnya dalam satu transaksi. */
    public boolean updateStatus(int idLaporan, int idAdmin, String status, String catatan) {
        SQLiteDatabase d = getWritableDatabase();
        d.beginTransaction();
        try {
            ContentValues v = new ContentValues();
            v.put("status", status);
            int rows = d.update("laporan", v, "id_laporan = ?", new String[]{String.valueOf(idLaporan)});
            if (rows <= 0) return false;

            ContentValues r = new ContentValues();
            r.put("id_laporan", idLaporan);
            r.put("id_admin", idAdmin);
            r.put("status", status);
            r.put("catatan", catatan);
            r.put("created_at", DateUtil.now());
            if (d.insert("riwayat_status", null, r) < 0) return false;

            d.setTransactionSuccessful();
            return true;
        } finally {
            d.endTransaction();
        }
    }

    /** status null = hitung semua laporan. */
    public int countLaporan(String status) {
        SQLiteDatabase d = getReadableDatabase();
        if (status == null) {
            return (int) DatabaseUtils.longForQuery(d, "SELECT COUNT(*) FROM laporan", null);
        }
        return (int) DatabaseUtils.longForQuery(d,
                "SELECT COUNT(*) FROM laporan WHERE status = ?", new String[]{status});
    }
}
