package com.laporsampah.app.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;

import androidx.appcompat.widget.Toolbar;

import com.google.android.material.textfield.TextInputEditText;
import com.laporsampah.app.R;
import com.laporsampah.app.api.ApiService;
import com.laporsampah.app.api.JsonHandler;

import org.json.JSONObject;

public class RegisterActivity extends BaseActivity {
    private TextInputEditText etNama;
    private TextInputEditText etEmail;
    private TextInputEditText etNoHp;
    private TextInputEditText etPassword;
    private TextInputEditText etKonfirmasi;
    private Button btnDaftar;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        etNama = findViewById(R.id.et_nama);
        etEmail = findViewById(R.id.et_email);
        etNoHp = findViewById(R.id.et_no_hp);
        etPassword = findViewById(R.id.et_password);
        etKonfirmasi = findViewById(R.id.et_konfirmasi);
        btnDaftar = findViewById(R.id.btn_daftar);
        progress = findViewById(R.id.progress);

        btnDaftar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                doRegister();
            }
        });
    }

    private void doRegister() {
        String nama = txt(etNama);
        String email = txt(etEmail);
        String noHp = txt(etNoHp);
        String password = etPassword.getText() == null ? "" : etPassword.getText().toString();
        String konfirmasi = etKonfirmasi.getText() == null ? "" : etKonfirmasi.getText().toString();

        if (nama.isEmpty()) {
            etNama.setError("Nama wajib diisi");
            return;
        }
        if (email.isEmpty()) {
            etEmail.setError("Email wajib diisi");
            return;
        }
        if (password.length() < 6) {
            etPassword.setError("Kata sandi minimal 6 karakter");
            return;
        }
        if (!password.equals(konfirmasi)) {
            etKonfirmasi.setError("Kata sandi tidak sama");
            return;
        }

        progress.setVisibility(View.VISIBLE);
        btnDaftar.setEnabled(false);
        JSONObject body = JsonHandler.body("nama", nama, "email", email,
                "no_hp", noHp, "password", password);
        api.request("POST", "/api/register", body, null, new ApiService.Callback() {
            @Override
            public void onResponse(JSONObject res) {
                progress.setVisibility(View.GONE);
                btnDaftar.setEnabled(true);
                if (JsonHandler.isSuccess(res)) {
                    toast("Registrasi berhasil, silakan login");
                    finish(); // kembali ke halaman login
                } else {
                    toast(res.optString("message", "Registrasi gagal"));
                }
            }
        });
    }
}
