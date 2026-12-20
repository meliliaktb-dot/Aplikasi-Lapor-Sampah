package com.laporsampah.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.google.android.material.textfield.TextInputEditText;
import com.laporsampah.app.R;
import com.laporsampah.app.api.JsonHandler;
import com.laporsampah.app.data.User;

import org.json.JSONObject;

public class LoginActivity extends BaseActivity {
    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private Button btnLogin;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (session.isLoggedIn()) {
            goHome();
            return;
        }
        setContentView(R.layout.activity_login);

        etEmail = findViewById(R.id.et_email);
        etPassword = findViewById(R.id.et_password);
        btnLogin = findViewById(R.id.btn_login);
        progress = findViewById(R.id.progress);
        TextView tvRegister = findViewById(R.id.tv_register);

        btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                doLogin();
            }
        });
        tvRegister.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(LoginActivity.this, RegisterActivity.class));
            }
        });
    }

    private void doLogin() {
        String email = txt(etEmail);
        String password = txt(etPassword);
        if (email.isEmpty()) {
            etEmail.setError("Email wajib diisi");
            return;
        }
        if (password.isEmpty()) {
            etPassword.setError("Kata sandi wajib diisi");
            return;
        }
        setLoading(true);
        JSONObject body = JsonHandler.body("email", email, "password", password);
        api.request("POST", "/api/login", body, null, new com.laporsampah.app.api.ApiService.Callback() {
            @Override
            public void onResponse(JSONObject res) {
                setLoading(false);
                if (JsonHandler.isSuccess(res)) {
                    User u = JsonHandler.userFromJson(res.optJSONObject("user"));
                    session.saveLogin(res.optString("token"), u);
                    goHome();
                } else {
                    toast(res.optString("message", "Login gagal"));
                }
            }
        });
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnLogin.setEnabled(!loading);
    }

    private void goHome() {
        Class<?> target = session.isAdmin() ? AdminActivity.class : MainActivity.class;
        Intent i = new Intent(this, target);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }
}
