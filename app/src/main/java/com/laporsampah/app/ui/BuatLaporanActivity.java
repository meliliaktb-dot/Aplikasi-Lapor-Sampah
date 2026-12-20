package com.laporsampah.app.ui;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.location.LocationManagerCompat;
import androidx.core.util.Consumer;

import com.google.android.material.textfield.TextInputEditText;
import com.laporsampah.app.R;
import com.laporsampah.app.api.ApiService;
import com.laporsampah.app.api.JsonHandler;
import com.laporsampah.app.util.ImageUtils;

import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Formulir pembuatan laporan: foto (kamera/galeri), lokasi GPS otomatis, judul, dan deskripsi. */
public class BuatLaporanActivity extends BaseActivity {

    private ImageView ivPreview;
    private TextView tvLokasi;
    private TextInputEditText etJudul;
    private TextInputEditText etDeskripsi;
    private TextInputEditText etAlamat;
    private Button btnKirim;
    private ProgressBar progress;

    private Bitmap fotoBitmap;
    private Uri cameraUri;
    private boolean hasLocation = false;
    private double latitude;
    private double longitude;
    private boolean destroyed = false;

    private final ActivityResultLauncher<Uri> takePicture = registerForActivityResult(
            new ActivityResultContracts.TakePicture(),
            new androidx.activity.result.ActivityResultCallback<Boolean>() {
                @Override
                public void onActivityResult(Boolean success) {
                    if (Boolean.TRUE.equals(success) && cameraUri != null) {
                        loadPhoto(cameraUri);
                    }
                }
            });

    private final ActivityResultLauncher<String> pickImage = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            new androidx.activity.result.ActivityResultCallback<Uri>() {
                @Override
                public void onActivityResult(Uri uri) {
                    if (uri != null) loadPhoto(uri);
                }
            });

    private final ActivityResultLauncher<String[]> permissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(),
            new androidx.activity.result.ActivityResultCallback<Map<String, Boolean>>() {
                @Override
                public void onActivityResult(Map<String, Boolean> result) {
                    if (hasLocationPermission()) {
                        fetchLocation();
                    } else {
                        tvLokasi.setText("Lokasi: izin lokasi ditolak");
                        toast("Izin lokasi diperlukan untuk menandai titik sampah");
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_buat_laporan);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        ivPreview = findViewById(R.id.iv_preview);
        tvLokasi = findViewById(R.id.tv_lokasi);
        etJudul = findViewById(R.id.et_judul);
        etDeskripsi = findViewById(R.id.et_deskripsi);
        etAlamat = findViewById(R.id.et_alamat);
        btnKirim = findViewById(R.id.btn_kirim);
        progress = findViewById(R.id.progress);

        if (savedInstanceState != null) {
            String saved = savedInstanceState.getString("camera_uri");
            if (saved != null) cameraUri = Uri.parse(saved);
        }

        findViewById(R.id.btn_kamera).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openCamera();
            }
        });
        findViewById(R.id.btn_galeri).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickImage.launch("image/*");
            }
        });
        findViewById(R.id.btn_lokasi).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                fetchLocation();
            }
        });
        btnKirim.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                kirim();
            }
        });

        fetchLocation(); // koordinat diambil otomatis saat formulir dibuka
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (cameraUri != null) outState.putString("camera_uri", cameraUri.toString());
    }

    @Override
    protected void onDestroy() {
        destroyed = true;
        super.onDestroy();
    }

    // ------------------------------------------------------------------ foto

    private void openCamera() {
        try {
            File dir = new File(getCacheDir(), "images");
            if (!dir.exists() && !dir.mkdirs()) {
                toast("Gagal menyiapkan folder foto");
                return;
            }
            File file = File.createTempFile("foto_", ".jpg", dir);
            cameraUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);
            takePicture.launch(cameraUri);
        } catch (IOException e) {
            toast("Gagal menyiapkan berkas foto");
        } catch (ActivityNotFoundException e) {
            toast("Aplikasi kamera tidak ditemukan, gunakan Pilih Galeri");
        }
    }

    private void loadPhoto(final Uri uri) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                final Bitmap bmp = ImageUtils.decodeFromUri(BuatLaporanActivity.this, uri, 1024);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (destroyed) return;
                        if (bmp == null) {
                            toast("Foto tidak dapat dibaca, coba lagi");
                            return;
                        }
                        fotoBitmap = bmp;
                        ivPreview.setImageBitmap(bmp);
                    }
                });
            }
        }).start();
    }

    // ---------------------------------------------------------------- lokasi

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressLint("MissingPermission")
    private void fetchLocation() {
        if (!hasLocationPermission()) {
            permissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION});
            return;
        }
        LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) {
            tvLokasi.setText("Lokasi: layanan lokasi tidak tersedia");
            return;
        }
        boolean gpsOn = lm.isProviderEnabled(LocationManager.GPS_PROVIDER);
        boolean netOn = lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
        if (!gpsOn && !netOn) {
            tvLokasi.setText("Lokasi: GPS nonaktif");
            showGpsDialog();
            return;
        }

        tvLokasi.setText("Lokasi: sedang mencari...");

        // Gunakan lokasi terakhir yang diketahui lebih dulu agar cepat tampil
        Location best = null;
        String[] providers = {LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER};
        for (String p : providers) {
            if (lm.isProviderEnabled(p)) {
                try {
                    Location l = lm.getLastKnownLocation(p);
                    if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
                } catch (SecurityException ignored) {
                    // izin sudah diperiksa di atas
                }
            }
        }
        if (best != null) applyLocation(best);

        // Lalu minta lokasi terbaru
        String provider = gpsOn ? LocationManager.GPS_PROVIDER : LocationManager.NETWORK_PROVIDER;
        try {
            LocationManagerCompat.getCurrentLocation(lm, provider,
                    (androidx.core.os.CancellationSignal) null,
                    ContextCompat.getMainExecutor(this), new Consumer<Location>() {
                        @Override
                        public void accept(Location location) {
                            if (destroyed) return;
                            if (location != null) {
                                applyLocation(location);
                            } else if (!hasLocation) {
                                tvLokasi.setText("Lokasi: tidak ditemukan. Pastikan GPS aktif lalu tekan Perbarui");
                            }
                        }
                    });
        } catch (SecurityException e) {
            tvLokasi.setText("Lokasi: izin lokasi ditolak");
        }
    }

    private void applyLocation(Location location) {
        latitude = location.getLatitude();
        longitude = location.getLongitude();
        hasLocation = true;
        tvLokasi.setText(String.format(Locale.US, "Lokasi: %.6f, %.6f", latitude, longitude));
        reverseGeocode(latitude, longitude);
    }

    /** Mengisi alamat otomatis dari koordinat (jika perangkat mendukung Geocoder). */
    private void reverseGeocode(final double lat, final double lon) {
        if (!etAlamat.getText().toString().trim().isEmpty()) return;
        new Thread(new Runnable() {
            @Override
            public void run() {
                String address = null;
                try {
                    if (Geocoder.isPresent()) {
                        Geocoder g = new Geocoder(BuatLaporanActivity.this, Locale.getDefault());
                        @SuppressWarnings("deprecation")
                        List<Address> list = g.getFromLocation(lat, lon, 1);
                        if (list != null && !list.isEmpty()) {
                            address = list.get(0).getAddressLine(0);
                        }
                    }
                } catch (Exception ignored) {
                    // alamat dapat diisi manual
                }
                final String result = address;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (!destroyed && result != null
                                && etAlamat.getText().toString().trim().isEmpty()) {
                            etAlamat.setText(result);
                        }
                    }
                });
            }
        }).start();
    }

    private void showGpsDialog() {
        new AlertDialog.Builder(this)
                .setTitle("GPS nonaktif")
                .setMessage("Aktifkan GPS agar lokasi tumpukan sampah dapat ditandai.")
                .setPositiveButton("Buka Pengaturan", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
                    }
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    // ---------------------------------------------------------------- kirim

    private void kirim() {
        final String judul = txt(etJudul);
        final String deskripsi = txt(etDeskripsi);
        final String alamat = txt(etAlamat);

        if (fotoBitmap == null) {
            toast("Laporan wajib melampirkan foto");
            return;
        }
        if (judul.isEmpty()) {
            etJudul.setError("Judul wajib diisi");
            return;
        }
        if (!hasLocation) {
            toast("Lokasi belum didapat. Pastikan GPS aktif lalu tekan Perbarui");
            fetchLocation();
            return;
        }

        setLoading(true);
        final Bitmap bitmap = fotoBitmap;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String base64 = ImageUtils.bitmapToBase64(bitmap, 75);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (destroyed) return;
                        kirimKeServer(judul, deskripsi, alamat, base64);
                    }
                });
            }
        }).start();
    }

    private void kirimKeServer(String judul, String deskripsi, String alamat, String fotoBase64) {
        JSONObject body = JsonHandler.body(
                "judul", judul,
                "deskripsi", deskripsi,
                "latitude", latitude,
                "longitude", longitude,
                "alamat", alamat,
                "foto", fotoBase64);
        api.request("POST", "/api/laporan", body, session.getToken(), new ApiService.Callback() {
            @Override
            public void onResponse(JSONObject res) {
                if (destroyed) return;
                setLoading(false);
                if (isUnauthorized(res)) return;
                if (JsonHandler.isSuccess(res)) {
                    toast("Laporan terkirim dengan status Menunggu");
                    finish();
                } else {
                    toast(res.optString("message", "Gagal mengirim laporan"));
                }
            }
        });
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnKirim.setEnabled(!loading);
    }
}
