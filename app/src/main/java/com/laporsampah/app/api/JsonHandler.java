package com.laporsampah.app.api;

import com.laporsampah.app.data.Laporan;
import com.laporsampah.app.data.RiwayatStatus;
import com.laporsampah.app.data.User;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Mengubah objek aplikasi menjadi JSON dan membaca JSON menjadi objek (JsonHandler pada Bab IV.4). */
public final class JsonHandler {
    private JsonHandler() {}

    // ---------------------------------------------------------- bantuan umum

    public static void put(JSONObject o, String key, Object value) {
        try {
            o.put(key, value);
        } catch (JSONException ignored) {
            // nilai tidak valid (mis. NaN) dilewati
        }
    }

    /** Membuat JSONObject dari pasangan kunci, nilai, kunci, nilai, ... */
    public static JSONObject body(Object... keyValues) {
        JSONObject o = new JSONObject();
        for (int i = 0; i + 1 < keyValues.length; i += 2) {
            put(o, String.valueOf(keyValues[i]), keyValues[i + 1]);
        }
        return o;
    }

    public static JSONObject success(int code, String message) {
        return body("status", "success", "code", code, "message", message);
    }

    public static JSONObject error(int code, String message) {
        return body("status", "error", "code", code, "message", message);
    }

    public static boolean isSuccess(JSONObject response) {
        return response != null && "success".equals(response.optString("status"));
    }

    public static String pretty(JSONObject o) {
        try {
            return o.toString(2);
        } catch (JSONException e) {
            return o.toString();
        }
    }

    // ------------------------------------------------------------------ User

    public static JSONObject userToJson(User u) {
        return body("id_user", u.idUser, "nama", u.nama, "email", u.email,
                "no_hp", u.noHp, "role", u.role, "created_at", u.createdAt);
    }

    public static User userFromJson(JSONObject o) {
        User u = new User();
        if (o == null) return u;
        u.idUser = o.optInt("id_user");
        u.nama = o.optString("nama", "");
        u.email = o.optString("email", "");
        u.noHp = o.optString("no_hp", "");
        u.role = o.optString("role", "");
        u.createdAt = o.optString("created_at", "");
        return u;
    }

    // --------------------------------------------------------------- Riwayat

    public static JSONObject riwayatToJson(RiwayatStatus r) {
        return body("id_riwayat", r.idRiwayat, "id_admin", r.idAdmin, "nama_admin", r.namaAdmin,
                "status", r.status, "catatan", r.catatan, "tanggal", r.createdAt);
    }

    public static RiwayatStatus riwayatFromJson(JSONObject o) {
        RiwayatStatus r = new RiwayatStatus();
        r.idRiwayat = o.optInt("id_riwayat");
        r.idAdmin = o.optInt("id_admin");
        r.namaAdmin = o.optString("nama_admin", "");
        r.status = o.optString("status", "");
        r.catatan = o.optString("catatan", "");
        r.createdAt = o.optString("tanggal", "");
        return r;
    }

    // --------------------------------------------------------------- Laporan

    public static JSONObject laporanToJson(Laporan l, boolean withRiwayat) {
        JSONObject o = body("id_laporan", l.idLaporan, "id_user", l.idUser,
                "nama_pelapor", l.namaPelapor, "judul", l.judul, "deskripsi", l.deskripsi,
                "foto", l.foto, "foto_url", l.fotoUrl,
                "latitude", l.latitude, "longitude", l.longitude, "alamat", l.alamat,
                "status_laporan", l.status, "tanggal", l.createdAt);
        if (withRiwayat) {
            JSONArray arr = new JSONArray();
            for (RiwayatStatus r : l.riwayat) {
                arr.put(riwayatToJson(r));
            }
            put(o, "riwayat", arr);
        }
        return o;
    }

    public static Laporan laporanFromJson(JSONObject o) {
        Laporan l = new Laporan();
        if (o == null) return l;
        l.idLaporan = o.optInt("id_laporan");
        l.idUser = o.optInt("id_user");
        l.namaPelapor = o.optString("nama_pelapor", "");
        l.judul = o.optString("judul", "");
        l.deskripsi = o.optString("deskripsi", "");
        l.foto = o.optString("foto", "");
        l.fotoUrl = o.optString("foto_url", "");
        l.latitude = o.optDouble("latitude", 0);
        l.longitude = o.optDouble("longitude", 0);
        l.alamat = o.optString("alamat", "");
        l.status = o.optString("status_laporan", "");
        l.createdAt = o.optString("tanggal", "");
        JSONArray arr = o.optJSONArray("riwayat");
        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                JSONObject ro = arr.optJSONObject(i);
                if (ro != null) l.riwayat.add(riwayatFromJson(ro));
            }
        }
        return l;
    }

    public static JSONArray laporanListToJson(List<Laporan> list) {
        JSONArray arr = new JSONArray();
        for (Laporan l : list) {
            arr.put(laporanToJson(l, false));
        }
        return arr;
    }

    public static List<Laporan> laporanListFromJson(JSONArray arr) {
        List<Laporan> list = new ArrayList<>();
        if (arr == null) return list;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null) list.add(laporanFromJson(o));
        }
        return list;
    }
}
