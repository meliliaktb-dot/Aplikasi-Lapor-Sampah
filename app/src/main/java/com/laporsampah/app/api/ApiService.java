package com.laporsampah.app.api;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.util.Patterns;

import com.laporsampah.app.data.DatabaseHelper;
import com.laporsampah.app.data.Laporan;
import com.laporsampah.app.data.User;
import com.laporsampah.app.util.Constants;
import com.laporsampah.app.util.SecurityUtil;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * REST API lokal. Aplikasi mengirim permintaan (metode + endpoint + JSON) dan menerima
 * respons JSON, persis seperti memanggil server. Datanya disimpan pada basis data SQLite.
 *
 * Endpoint (Tabel 8): POST /api/register, POST /api/login, GET /api/laporan,
 * GET /api/laporan/{id}, POST /api/laporan, PUT /api/laporan/{id}/status,
 * GET /api/statistik, serta GET/PUT /api/profil.
 */
public class ApiService {

    public interface Callback {
        void onResponse(JSONObject response);
    }

    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Pattern P_DETAIL = Pattern.compile("^/api/laporan/(\\d+)$");
    private static final Pattern P_STATUS = Pattern.compile("^/api/laporan/(\\d+)/status$");

    private final Context context;
    private final DatabaseHelper db;

    public ApiService(Context context) {
        this.context = context.getApplicationContext();
        this.db = DatabaseHelper.getInstance(this.context);
    }

    /** Menjalankan permintaan di thread latar belakang, hasilnya dikirim ke thread utama. */
    public void request(final String method, final String endpoint, final JSONObject body,
                        final String token, final Callback callback) {
        EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                JSONObject res;
                try {
                    res = handle(method, endpoint, body, token);
                } catch (Exception e) {
                    res = JsonHandler.error(500, "Terjadi kesalahan pada server: " + e.getMessage());
                }
                final JSONObject out = res;
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        callback.onResponse(out);
                    }
                });
            }
        });
    }

    // ---------------------------------------------------------------- router

    public JSONObject handle(String method, String endpoint, JSONObject body, String token) {
        String path = endpoint;
        String query = "";
        int q = endpoint.indexOf('?');
        if (q >= 0) {
            path = endpoint.substring(0, q);
            query = endpoint.substring(q + 1);
        }
        if (path.length() > 1 && path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }
        Map<String, String> params = parseQuery(query);
        String m = method.toUpperCase(Locale.ROOT);
        JSONObject b = body == null ? new JSONObject() : body;

        if (m.equals("POST") && path.equals("/api/register")) return register(b);
        if (m.equals("POST") && path.equals("/api/login")) return login(b);

        // Endpoint lain wajib memakai token
        SecurityUtil.TokenInfo auth = SecurityUtil.verifyToken(token);
        if (auth == null || db.getUserById(auth.idUser) == null) {
            return JsonHandler.error(401, "Sesi tidak valid atau sudah berakhir, silakan login kembali");
        }

        if (path.equals("/api/profil")) {
            if (m.equals("GET")) return getProfil(auth);
            if (m.equals("PUT")) return updateProfil(auth, b);
        }
        if (path.equals("/api/statistik") && m.equals("GET")) return statistik(auth);
        if (path.equals("/api/laporan")) {
            if (m.equals("GET")) return listLaporan(auth, params);
            if (m.equals("POST")) return createLaporan(auth, b);
        }
        Matcher md = P_DETAIL.matcher(path);
        if (md.matches() && m.equals("GET")) {
            return detailLaporan(Integer.parseInt(md.group(1)));
        }
        Matcher ms = P_STATUS.matcher(path);
        if (ms.matches() && m.equals("PUT")) {
            return updateStatus(auth, Integer.parseInt(ms.group(1)), b);
        }
        return JsonHandler.error(404, "Endpoint tidak ditemukan: " + m + " " + path);
    }

    private static Map<String, String> parseQuery(String query) {
        Map<String, String> map = new HashMap<>();
        if (query == null || query.isEmpty()) return map;
        for (String pair : query.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0) {
                map.put(pair.substring(0, eq), pair.substring(eq + 1));
            }
        }
        return map;
    }

    // ------------------------------------------------------------- bantuan

    private File uploadsDir() {
        File dir = new File(context.getFilesDir(), "uploads");
        if (!dir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
        return dir;
    }

    private void prepare(Laporan l) {
        if (l.foto != null && !l.foto.isEmpty()) {
            l.fotoUrl = new File(uploadsDir(), l.foto).getAbsolutePath();
        }
    }

    // ------------------------------------------------------------ endpoint

    private JSONObject register(JSONObject b) {
        String nama = b.optString("nama", "").trim();
        String email = b.optString("email", "").trim().toLowerCase(Locale.ROOT);
        String password = b.optString("password", "");
        String noHp = b.optString("no_hp", "").trim();

        if (nama.isEmpty() || email.isEmpty() || password.isEmpty()) {
            return JsonHandler.error(400, "Nama, email, dan kata sandi wajib diisi");
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            return JsonHandler.error(400, "Format email tidak valid");
        }
        if (password.length() < 6) {
            return JsonHandler.error(400, "Kata sandi minimal 6 karakter");
        }
        if (db.emailExists(email)) {
            return JsonHandler.error(409, "Email sudah terdaftar");
        }
        long id = db.insertUser(nama, email, SecurityUtil.hashPassword(password), noHp,
                Constants.ROLE_MASYARAKAT);
        if (id < 0) {
            return JsonHandler.error(500, "Gagal menyimpan data pengguna");
        }
        User u = db.getUserById((int) id);
        JSONObject res = JsonHandler.success(201, "Registrasi berhasil, silakan login");
        JsonHandler.put(res, "user", JsonHandler.userToJson(u));
        return res;
    }

    private JSONObject login(JSONObject b) {
        String email = b.optString("email", "").trim().toLowerCase(Locale.ROOT);
        String password = b.optString("password", "");
        if (email.isEmpty() || password.isEmpty()) {
            return JsonHandler.error(400, "Email dan kata sandi wajib diisi");
        }
        User u = db.getUserByEmail(email);
        if (u == null || !SecurityUtil.verifyPassword(password, u.passwordHash)) {
            return JsonHandler.error(401, "Login gagal: email atau kata sandi salah");
        }
        JSONObject res = JsonHandler.success(200, "Login berhasil");
        JsonHandler.put(res, "token", SecurityUtil.createToken(u.idUser, u.role));
        JsonHandler.put(res, "user", JsonHandler.userToJson(u));
        return res;
    }

    private JSONObject getProfil(SecurityUtil.TokenInfo auth) {
        User u = db.getUserById(auth.idUser);
        JSONObject res = JsonHandler.success(200, "OK");
        JsonHandler.put(res, "user", JsonHandler.userToJson(u));
        return res;
    }

    private JSONObject updateProfil(SecurityUtil.TokenInfo auth, JSONObject b) {
        String nama = b.optString("nama", "").trim();
        String noHp = b.optString("no_hp", "").trim();
        String passLama = b.optString("password_lama", "");
        String passBaru = b.optString("password_baru", "");
        if (nama.isEmpty()) {
            return JsonHandler.error(400, "Nama tidak boleh kosong");
        }
        User u = db.getUserById(auth.idUser);
        if (!passBaru.isEmpty()) {
            if (!SecurityUtil.verifyPassword(passLama, u.passwordHash)) {
                return JsonHandler.error(400, "Kata sandi lama tidak sesuai");
            }
            if (passBaru.length() < 6) {
                return JsonHandler.error(400, "Kata sandi baru minimal 6 karakter");
            }
            db.updateUserPassword(auth.idUser, SecurityUtil.hashPassword(passBaru));
        }
        db.updateUserProfile(auth.idUser, nama, noHp);
        JSONObject res = JsonHandler.success(200, "Profil berhasil diperbarui");
        JsonHandler.put(res, "user", JsonHandler.userToJson(db.getUserById(auth.idUser)));
        return res;
    }

    private JSONObject listLaporan(SecurityUtil.TokenInfo auth, Map<String, String> params) {
        Integer idUser = null;
        if ("1".equals(params.get("mine"))) {
            idUser = auth.idUser;
        }
        List<Laporan> list = db.getLaporanList(idUser, params.get("status"));
        for (Laporan l : list) {
            prepare(l);
        }
        JSONObject res = JsonHandler.success(200, "OK");
        JsonHandler.put(res, "total", list.size());
        JsonHandler.put(res, "data", JsonHandler.laporanListToJson(list));
        return res;
    }

    private JSONObject detailLaporan(int id) {
        Laporan l = db.getLaporanById(id);
        if (l == null) {
            return JsonHandler.error(404, "Laporan tidak ditemukan");
        }
        prepare(l);
        JSONObject res = JsonHandler.success(200, "OK");
        JsonHandler.put(res, "data", JsonHandler.laporanToJson(l, true));
        return res;
    }

    private JSONObject createLaporan(SecurityUtil.TokenInfo auth, JSONObject b) {
        if (!Constants.ROLE_MASYARAKAT.equals(auth.role)) {
            return JsonHandler.error(403, "Hanya masyarakat yang dapat membuat laporan");
        }
        String judul = b.optString("judul", "").trim();
        String deskripsi = b.optString("deskripsi", "").trim();
        String alamat = b.optString("alamat", "").trim();
        String fotoB64 = b.optString("foto", "");

        if (judul.isEmpty()) {
            return JsonHandler.error(400, "Judul laporan wajib diisi");
        }
        if (judul.length() > 150) {
            return JsonHandler.error(400, "Judul maksimal 150 karakter");
        }
        if (fotoB64.isEmpty()) {
            return JsonHandler.error(400, "Laporan wajib melampirkan foto");
        }
        if (!b.has("latitude") || !b.has("longitude")) {
            return JsonHandler.error(400, "Koordinat lokasi (GPS) wajib diisi");
        }
        double lat = b.optDouble("latitude");
        double lon = b.optDouble("longitude");
        if (Double.isNaN(lat) || Double.isNaN(lon) || Math.abs(lat) > 90 || Math.abs(lon) > 180) {
            return JsonHandler.error(400, "Koordinat lokasi tidak valid");
        }

        byte[] bytes;
        try {
            bytes = Base64.decode(fotoB64, Base64.DEFAULT);
        } catch (IllegalArgumentException e) {
            return JsonHandler.error(400, "Data foto tidak valid");
        }
        if (bytes.length == 0) {
            return JsonHandler.error(400, "Data foto tidak valid");
        }

        String fileName = "laporan_" + System.currentTimeMillis() + ".jpg";
        File out = new File(uploadsDir(), fileName);
        try (FileOutputStream fos = new FileOutputStream(out)) {
            fos.write(bytes);
        } catch (IOException e) {
            return JsonHandler.error(500, "Gagal menyimpan foto");
        }

        Laporan l = new Laporan();
        l.idUser = auth.idUser;
        l.judul = judul;
        l.deskripsi = deskripsi;
        l.alamat = alamat;
        l.foto = fileName;
        l.latitude = lat;
        l.longitude = lon;
        long id = db.insertLaporan(l);
        if (id < 0) {
            //noinspection ResultOfMethodCallIgnored
            out.delete();
            return JsonHandler.error(500, "Gagal menyimpan laporan");
        }
        Laporan saved = db.getLaporanById((int) id);
        prepare(saved);
        JSONObject res = JsonHandler.success(201, "Laporan berhasil dikirim dengan status Menunggu");
        JsonHandler.put(res, "data", JsonHandler.laporanToJson(saved, true));
        return res;
    }

    private JSONObject updateStatus(SecurityUtil.TokenInfo auth, int id, JSONObject b) {
        if (!Constants.ROLE_ADMIN.equals(auth.role)) {
            return JsonHandler.error(403, "Hanya admin yang dapat mengubah status laporan");
        }
        String status = b.optString("status", "").trim();
        String catatan = b.optString("catatan", "").trim();
        boolean valid = false;
        for (String s : Constants.SEMUA_STATUS) {
            if (s.equals(status)) valid = true;
        }
        if (!valid) {
            return JsonHandler.error(400, "Status tidak valid");
        }
        if (Constants.STATUS_DITOLAK.equals(status) && catatan.isEmpty()) {
            return JsonHandler.error(400, "Catatan (alasan penolakan) wajib diisi");
        }
        if (db.getLaporanById(id) == null) {
            return JsonHandler.error(404, "Laporan tidak ditemukan");
        }
        if (!db.updateStatus(id, auth.idUser, status, catatan)) {
            return JsonHandler.error(500, "Gagal mengubah status laporan");
        }
        Laporan l = db.getLaporanById(id);
        prepare(l);
        JSONObject res = JsonHandler.success(200, "Status laporan diubah menjadi " + status);
        JsonHandler.put(res, "data", JsonHandler.laporanToJson(l, true));
        return res;
    }

    private JSONObject statistik(SecurityUtil.TokenInfo auth) {
        if (!Constants.ROLE_ADMIN.equals(auth.role)) {
            return JsonHandler.error(403, "Hanya admin yang dapat melihat statistik");
        }
        JSONObject data = JsonHandler.body(
                "total", db.countLaporan(null),
                "menunggu", db.countLaporan(Constants.STATUS_MENUNGGU),
                "diproses", db.countLaporan(Constants.STATUS_DIPROSES),
                "selesai", db.countLaporan(Constants.STATUS_SELESAI),
                "ditolak", db.countLaporan(Constants.STATUS_DITOLAK));
        JSONObject res = JsonHandler.success(200, "OK");
        JsonHandler.put(res, "data", data);
        return res;
    }
}
