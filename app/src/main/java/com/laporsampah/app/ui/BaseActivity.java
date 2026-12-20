package com.laporsampah.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.laporsampah.app.api.ApiService;
import com.laporsampah.app.util.SessionManager;

import org.json.JSONObject;

public abstract class BaseActivity extends AppCompatActivity {
    protected SessionManager session;
    protected ApiService api;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = new SessionManager(this);
        api = new ApiService(this);
    }

    protected void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    protected String txt(TextView v) {
        return v.getText() == null ? "" : v.getText().toString().trim();
    }

    /** Jika token kedaluwarsa, pengguna dikembalikan ke halaman login. */
    protected boolean isUnauthorized(JSONObject res) {
        if (res.optInt("code") == 401 && session.isLoggedIn()) {
            toast(res.optString("message"));
            logout();
            return true;
        }
        return false;
    }

    protected void logout() {
        session.clear();
        Intent i = new Intent(this, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
