package com.laporsampah.app.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.widget.Toolbar;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.laporsampah.app.R;
import com.laporsampah.app.api.ApiService;
import com.laporsampah.app.api.JsonHandler;
import com.laporsampah.app.data.Laporan;
import com.laporsampah.app.util.Constants;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Halaman admin: statistik laporan, filter status, daftar seluruh laporan, ekspor JSON. */
public class AdminActivity extends BaseActivity {
    private LaporanAdapter adapter;
    private TextView tvEmpty;
    private ProgressBar progress;
    private TextView tvTotal;
    private TextView tvMenunggu;
    private TextView tvDiproses;
    private TextView tvSelesai;
    private TextView tvDitolak;
    private String filter = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Panel Admin");
            getSupportActionBar().setSubtitle(session.getNama());
        }

        tvEmpty = findViewById(R.id.tv_empty);
        progress = findViewById(R.id.progress);
        tvTotal = findViewById(R.id.tv_total);
        tvMenunggu = findViewById(R.id.tv_menunggu);
        tvDiproses = findViewById(R.id.tv_diproses);
        tvSelesai = findViewById(R.id.tv_selesai);
        tvDitolak = findViewById(R.id.tv_ditolak);

        RecyclerView rv = findViewById(R.id.rv);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new LaporanAdapter(new LaporanAdapter.OnItemClick() {
            @Override
            public void onClick(Laporan laporan) {
                Intent i = new Intent(AdminActivity.this, DetailLaporanActivity.class);
                i.putExtra(Constants.EXTRA_ID_LAPORAN, laporan.idLaporan);
                startActivity(i);
            }
        });
        rv.setAdapter(adapter);

        String[] opsi = new String[Constants.SEMUA_STATUS.length + 1];
        opsi[0] = "Semua";
        System.arraycopy(Constants.SEMUA_STATUS, 0, opsi, 1, Constants.SEMUA_STATUS.length);
        ArrayAdapter<String> spAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, opsi);
        spAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        Spinner spn = findViewById(R.id.spn_filter);
        spn.setAdapter(spAdapter);
        spn.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String s = position == 0 ? "" : Constants.SEMUA_STATUS[position - 1];
                if (!s.equals(filter)) {
                    filter = s;
                    loadReports();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadStats();
        loadReports();
    }

    private void loadStats() {
        api.request("GET", "/api/statistik", null, session.getToken(), new ApiService.Callback() {
            @Override
            public void onResponse(JSONObject res) {
                if (isFinishing()) return;
                if (isUnauthorized(res)) return;
                if (JsonHandler.isSuccess(res)) {
                    JSONObject d = res.optJSONObject("data");
                    if (d == null) return;
                    tvTotal.setText(String.valueOf(d.optInt("total")));
                    tvMenunggu.setText(String.valueOf(d.optInt("menunggu")));
                    tvDiproses.setText(String.valueOf(d.optInt("diproses")));
                    tvSelesai.setText(String.valueOf(d.optInt("selesai")));
                    tvDitolak.setText(String.valueOf(d.optInt("ditolak")));
                }
            }
        });
    }

    private void loadReports() {
        progress.setVisibility(View.VISIBLE);
        String endpoint = filter.isEmpty() ? "/api/laporan" : "/api/laporan?status=" + filter;
        api.request("GET", endpoint, null, session.getToken(), new ApiService.Callback() {
            @Override
            public void onResponse(JSONObject res) {
                if (isFinishing()) return;
                progress.setVisibility(View.GONE);
                if (isUnauthorized(res)) return;
                if (JsonHandler.isSuccess(res)) {
                    List<Laporan> list = JsonHandler.laporanListFromJson(res.optJSONArray("data"));
                    adapter.setItems(list);
                    tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
                } else {
                    toast(res.optString("message", "Gagal memuat laporan"));
                }
            }
        });
    }

    private void exportJson() {
        api.request("GET", "/api/laporan", null, session.getToken(), new ApiService.Callback() {
            @Override
            public void onResponse(JSONObject res) {
                if (isFinishing()) return;
                if (isUnauthorized(res)) return;
                if (!JsonHandler.isSuccess(res)) {
                    toast(res.optString("message", "Gagal mengekspor data"));
                    return;
                }
                try {
                    File dir = new File(getCacheDir(), "exports");
                    if (!dir.exists() && !dir.mkdirs()) {
                        toast("Gagal menyiapkan folder ekspor");
                        return;
                    }
                    File f = new File(dir, "laporan_export.json");
                    try (FileOutputStream fos = new FileOutputStream(f)) {
                        fos.write(JsonHandler.pretty(res).getBytes(StandardCharsets.UTF_8));
                    }
                    Uri uri = FileProvider.getUriForFile(AdminActivity.this,
                            getPackageName() + ".fileprovider", f);
                    Intent send = new Intent(Intent.ACTION_SEND);
                    send.setType("application/json");
                    send.putExtra(Intent.EXTRA_STREAM, uri);
                    send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(send, "Ekspor data laporan (JSON)"));
                } catch (IOException e) {
                    toast("Gagal mengekspor: " + e.getMessage());
                }
            }
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_admin, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_export) {
            exportJson();
            return true;
        } else if (id == R.id.action_profil) {
            startActivity(new Intent(this, ProfilActivity.class));
            return true;
        } else if (id == R.id.action_logout) {
            logout();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
