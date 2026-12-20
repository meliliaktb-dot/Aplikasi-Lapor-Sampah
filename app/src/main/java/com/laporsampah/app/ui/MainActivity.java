package com.laporsampah.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.laporsampah.app.R;
import com.laporsampah.app.api.ApiService;
import com.laporsampah.app.api.JsonHandler;
import com.laporsampah.app.data.Laporan;
import com.laporsampah.app.util.Constants;

import org.json.JSONObject;

import java.util.List;

/** Beranda masyarakat: daftar laporan milik sendiri atau semua laporan. */
public class MainActivity extends BaseActivity {
    private LaporanAdapter adapter;
    private TextView tvEmpty;
    private ProgressBar progress;
    private boolean showMine = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Halo, " + session.getNama());
        }

        tvEmpty = findViewById(R.id.tv_empty);
        progress = findViewById(R.id.progress);
        RecyclerView rv = findViewById(R.id.rv);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new LaporanAdapter(new LaporanAdapter.OnItemClick() {
            @Override
            public void onClick(Laporan laporan) {
                Intent i = new Intent(MainActivity.this, DetailLaporanActivity.class);
                i.putExtra(Constants.EXTRA_ID_LAPORAN, laporan.idLaporan);
                startActivity(i);
            }
        });
        rv.setAdapter(adapter);

        MaterialButtonToggleGroup toggle = findViewById(R.id.toggle);
        toggle.addOnButtonCheckedListener(new MaterialButtonToggleGroup.OnButtonCheckedListener() {
            @Override
            public void onButtonChecked(MaterialButtonToggleGroup group, int checkedId, boolean isChecked) {
                if (isChecked) {
                    showMine = checkedId == R.id.btn_mine;
                    loadData();
                }
            }
        });

        ExtendedFloatingActionButton fab = findViewById(R.id.fab_add);
        fab.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, BuatLaporanActivity.class));
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        progress.setVisibility(View.VISIBLE);
        String endpoint = showMine ? "/api/laporan?mine=1" : "/api/laporan";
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

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_profil) {
            startActivity(new Intent(this, ProfilActivity.class));
            return true;
        } else if (id == R.id.action_logout) {
            logout();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
