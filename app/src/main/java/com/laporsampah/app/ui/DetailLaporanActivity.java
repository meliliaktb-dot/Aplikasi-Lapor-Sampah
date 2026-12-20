package com.laporsampah.app.ui;

import android.content.ActivityNotFoundException;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.textfield.TextInputEditText;
import com.laporsampah.app.R;
import com.laporsampah.app.api.ApiService;
import com.laporsampah.app.api.JsonHandler;
import com.laporsampah.app.data.Laporan;
import com.laporsampah.app.data.RiwayatStatus;
import com.laporsampah.app.util.Constants;
import com.laporsampah.app.util.ImageLoader;
import com.laporsampah.app.util.StatusUtil;

import org.json.JSONObject;

import java.util.Locale;

/** Detail laporan, alur status, riwayat; admin dapat mengubah status di halaman ini. */
public class DetailLaporanActivity extends BaseActivity {
    private int idLaporan;
    private Laporan current;
    private JSONObject lastResponse;

    private ImageView ivFoto;
    private TextView tvJudul;
    private TextView tvStatus;
    private TextView tvPelapor;
    private TextView tvTanggal;
    private TextView tvAlamat;
    private TextView tvKoordinat;
    private TextView tvDeskripsi;
    private TextView tvAlur;
    private TextView tvRiwayatKosong;
    private LinearLayout llRiwayat;
    private View panelAdmin;
    private Spinner spnStatus;
    private TextInputEditText etCatatan;
    private Button btnSimpan;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        idLaporan = getIntent().getIntExtra(Constants.EXTRA_ID_LAPORAN, -1);
        if (idLaporan < 0) {
            finish();
            return;
        }

        ivFoto = findViewById(R.id.iv_foto);
        tvJudul = findViewById(R.id.tv_judul);
        tvStatus = findViewById(R.id.tv_status);
        tvPelapor = findViewById(R.id.tv_pelapor);
        tvTanggal = findViewById(R.id.tv_tanggal);
        tvAlamat = findViewById(R.id.tv_alamat);
        tvKoordinat = findViewById(R.id.tv_koordinat);
        tvDeskripsi = findViewById(R.id.tv_deskripsi);
        tvAlur = findViewById(R.id.tv_alur);
        tvRiwayatKosong = findViewById(R.id.tv_riwayat_kosong);
        llRiwayat = findViewById(R.id.ll_riwayat);
        panelAdmin = findViewById(R.id.panel_admin);
        spnStatus = findViewById(R.id.spn_status);
        etCatatan = findViewById(R.id.et_catatan);
        btnSimpan = findViewById(R.id.btn_simpan_status);
        progress = findViewById(R.id.progress);

        ArrayAdapter<String> statusAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, Constants.SEMUA_STATUS);
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnStatus.setAdapter(statusAdapter);

        panelAdmin.setVisibility(session.isAdmin() ? View.VISIBLE : View.GONE);

        findViewById(R.id.btn_peta).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                bukaPeta();
            }
        });
        findViewById(R.id.btn_json).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                tampilkanJson();
            }
        });
        btnSimpan.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                simpanStatus();
            }
        });

        loadDetail();
    }

    private void loadDetail() {
        progress.setVisibility(View.VISIBLE);
        api.request("GET", "/api/laporan/" + idLaporan, null, session.getToken(), new ApiService.Callback() {
            @Override
            public void onResponse(JSONObject res) {
                if (isFinishing()) return;
                progress.setVisibility(View.GONE);
                if (isUnauthorized(res)) return;
                if (JsonHandler.isSuccess(res)) {
                    lastResponse = res;
                    current = JsonHandler.laporanFromJson(res.optJSONObject("data"));
                    bind(current);
                } else {
                    toast(res.optString("message", "Gagal memuat detail laporan"));
                }
            }
        });
    }

    private void bind(Laporan l) {
        ImageLoader.load(ivFoto, l.fotoUrl, 1024);
        tvJudul.setText(l.judul);
        StatusUtil.applyBadge(tvStatus, l.status);
        tvPelapor.setText("Pelapor: " + l.namaPelapor);
        tvTanggal.setText("Dilaporkan: " + l.createdAt);
        tvAlamat.setText(l.alamat.isEmpty() ? "Alamat belum diisi" : l.alamat);
        tvKoordinat.setText(String.format(Locale.US, "Koordinat: %.6f, %.6f", l.latitude, l.longitude));
        tvDeskripsi.setText(l.deskripsi.isEmpty() ? "-" : l.deskripsi);
        tvAlur.setText(buildAlur(l.status));

        llRiwayat.removeAllViews();
        tvRiwayatKosong.setVisibility(l.riwayat.isEmpty() ? View.VISIBLE : View.GONE);
        for (RiwayatStatus r : l.riwayat) {
            View item = getLayoutInflater().inflate(R.layout.item_riwayat, llRiwayat, false);
            TextView judul = item.findViewById(R.id.tv_riwayat_judul);
            TextView info = item.findViewById(R.id.tv_riwayat_info);
            TextView catatan = item.findViewById(R.id.tv_riwayat_catatan);
            judul.setText("Status: " + r.status);
            info.setText(r.createdAt + "  •  oleh " + r.namaAdmin);
            if (r.catatan.isEmpty()) {
                catatan.setVisibility(View.GONE);
            } else {
                catatan.setText("Catatan: " + r.catatan);
            }
            llRiwayat.addView(item);
        }

        for (int i = 0; i < Constants.SEMUA_STATUS.length; i++) {
            if (Constants.SEMUA_STATUS[i].equals(l.status)) {
                spnStatus.setSelection(i);
            }
        }
    }

    private CharSequence buildAlur(String status) {
        String[] stages = Constants.STATUS_DITOLAK.equals(status)
                ? new String[]{Constants.STATUS_MENUNGGU, Constants.STATUS_DITOLAK}
                : new String[]{Constants.STATUS_MENUNGGU, Constants.STATUS_DIPROSES, Constants.STATUS_SELESAI};
        int currentIdx = 0;
        for (int i = 0; i < stages.length; i++) {
            if (stages[i].equals(status)) currentIdx = i;
        }
        SpannableStringBuilder sb = new SpannableStringBuilder();
        for (int i = 0; i < stages.length; i++) {
            if (i > 0) sb.append("  →  ");
            int start = sb.length();
            sb.append(stages[i]);
            int end = sb.length();
            int color = i <= currentIdx ? StatusUtil.colorFor(status) : Color.GRAY;
            sb.setSpan(new ForegroundColorSpan(color), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            if (i == currentIdx) {
                sb.setSpan(new StyleSpan(Typeface.BOLD), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        return sb;
    }

    private void simpanStatus() {
        String status = (String) spnStatus.getSelectedItem();
        String catatan = txt(etCatatan);
        if (status == null) return;
        if (Constants.STATUS_DITOLAK.equals(status) && catatan.isEmpty()) {
            etCatatan.setError("Catatan wajib diisi jika laporan ditolak");
            return;
        }
        progress.setVisibility(View.VISIBLE);
        btnSimpan.setEnabled(false);
        JSONObject body = JsonHandler.body("status", status, "catatan", catatan);
        api.request("PUT", "/api/laporan/" + idLaporan + "/status", body, session.getToken(),
                new ApiService.Callback() {
                    @Override
                    public void onResponse(JSONObject res) {
                        if (isFinishing()) return;
                        progress.setVisibility(View.GONE);
                        btnSimpan.setEnabled(true);
                        if (isUnauthorized(res)) return;
                        if (JsonHandler.isSuccess(res)) {
                            toast(res.optString("message", "Status diperbarui"));
                            etCatatan.setText("");
                            lastResponse = res;
                            current = JsonHandler.laporanFromJson(res.optJSONObject("data"));
                            bind(current);
                        } else {
                            toast(res.optString("message", "Gagal mengubah status"));
                        }
                    }
                });
    }

    private void bukaPeta() {
        if (current == null) return;
        String lat = String.format(Locale.US, "%.6f", current.latitude);
        String lon = String.format(Locale.US, "%.6f", current.longitude);
        Uri geo = Uri.parse("geo:" + lat + "," + lon + "?q=" + lat + "," + lon
                + "(" + Uri.encode(current.judul) + ")");
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, geo));
        } catch (ActivityNotFoundException e) {
            Uri web = Uri.parse("https://www.openstreetmap.org/?mlat=" + lat + "&mlon=" + lon
                    + "#map=17/" + lat + "/" + lon);
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, web));
            } catch (ActivityNotFoundException e2) {
                toast("Tidak ada aplikasi peta atau browser untuk membuka lokasi");
            }
        }
    }

    private void tampilkanJson() {
        if (lastResponse == null) {
            toast("Data belum dimuat");
            return;
        }
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        ScrollView sv = new ScrollView(this);
        TextView tv = new TextView(this);
        tv.setText(JsonHandler.pretty(lastResponse));
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setTextSize(11);
        tv.setTextIsSelectable(true);
        tv.setPadding(pad, pad, pad, pad);
        sv.addView(tv);
        new AlertDialog.Builder(this)
                .setTitle("Respons JSON (GET /api/laporan/" + idLaporan + ")")
                .setView(sv)
                .setPositiveButton("Tutup", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.dismiss();
                    }
                })
                .show();
    }
}
