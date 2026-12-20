package com.laporsampah.app.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.laporsampah.app.data.User;

/** Menyimpan token login dan data singkat pengguna di SharedPreferences. */
public class SessionManager {
    private static final String PREF = "lapor_sampah_session";
    private final SharedPreferences sp;

    public SessionManager(Context context) {
        sp = context.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public void saveLogin(String token, User u) {
        sp.edit()
                .putString("token", token)
                .putInt("id_user", u.idUser)
                .putString("nama", u.nama)
                .putString("email", u.email)
                .putString("role", u.role)
                .apply();
    }

    public String getToken() { return sp.getString("token", ""); }
    public boolean isLoggedIn() { return !getToken().isEmpty(); }
    public int getIdUser() { return sp.getInt("id_user", -1); }
    public String getNama() { return sp.getString("nama", ""); }
    public String getEmail() { return sp.getString("email", ""); }
    public String getRole() { return sp.getString("role", Constants.ROLE_MASYARAKAT); }
    public boolean isAdmin() { return Constants.ROLE_ADMIN.equals(getRole()); }

    public void updateNama(String nama) { sp.edit().putString("nama", nama).apply(); }

    public void clear() { sp.edit().clear().apply(); }
}
