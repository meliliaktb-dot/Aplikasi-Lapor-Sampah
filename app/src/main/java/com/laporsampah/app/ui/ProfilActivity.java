package com.laporsampah.app.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.widget.Toolbar;

import com.google.android.material.textfield.TextInputEditText;
import com.laporsampah.app.R;
import com.laporsampah.app.api.ApiService;
import com.laporsampah.app.api.JsonHandler;
import com.laporsampah.app.data.User;

import org.json.JSONObject;

public class ProfilActivity extends BaseActivity {
    private TextView tvEmail;
    private TextView tvRole;
    private TextInputEditText etNama;
    private TextInputEditText etNoHp;
    private TextInputEditText etPasswordLama;
    private TextInputEditText etPasswordBaru;
    private Button btnSimpan;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profil);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        tvEmail = findViewById(R.id.tv_email);
        tvRole = findViewById(R.id.tv_role);
        etNama = findViewById(R.id.et_nama);
        etNoHp = findViewById(R.id.et_no_hp);
        etPasswordLama = findViewById(R.id.et_password_lama);
        etPasswordBaru = findViewById(R.id.et_password_baru);
        btnSimpan = findViewById(R.id.btn_simpan);
        progress = findViewById(R.id.progress);

        btnSimpan.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                simpan();
            }
        });
        loadProfil();
    }

    private void bind(User u) {
        tvEmail.setText(u.email);
        tvRole.setText("Peran: " + u.role);
        etNama.setText(u.nama);
        etNoHp.setText(u.noHp);
    }

    private void loadProfil() {
        api.request("GET", "/api/profil", null, session.getToken(), new ApiService.Callback() {
            @Override
            public void onResponse(JSONObject res) {
                if (isFinishing()) return;
                if (isUnauthorized(res)) return;
                if (JsonHandler.isSuccess(res)) {
                    bind(JsonHandler.userFromJson(res.optJSONObject("user")));
                } else {
                    toast(res.optString("message", "Gagal memuat profil"));
                }
            }
        });
    }

    private void simpan() {
        String nama = txt(etNama);
        if (nama.isEmpty()) {
            etNama.setError("Nama wajib diisi");
            return;
        }
        String lama = etPasswordLama.getText() == null ? "" : etPasswordLama.getText().toString();
        String baru = etPasswordBaru.getText() == null ? "" : etPasswordBaru.getText().toString();

        progress.setVisibility(View.VISIBLE);
        btnSimpan.setEnabled(false);
        JSONObject body = JsonHandler.body("nama", nama, "no_hp", txt(etNoHp),
                "password_lama", lama, "password_baru", baru);
        api.request("PUT", "/api/profil", body, session.getToken(), new ApiService.Callback() {
            @Override
            public void onResponse(JSONObject res) {
                if (isFinishing()) return;
                progress.setVisibility(View.GONE);
                btnSimpan.setEnabled(true);
                if (isUnauthorized(res)) return;
                if (JsonHandler.isSuccess(res)) {
                    User u = JsonHandler.userFromJson(res.optJSONObject("user"));
                    session.updateNama(u.nama);
                    bind(u);
                    etPasswordLama.setText("");
                    etPasswordBaru.setText("");
                    toast("Profil berhasil diperbarui");
                } else {
                    toast(res.optString("message", "Gagal menyimpan profil"));
                }
            }
        });
    }
}
