package com.laporsampah.app.data;

import java.util.ArrayList;
import java.util.List;

public class Laporan {
    public int idLaporan;
    public int idUser;
    public String namaPelapor = "";
    public String judul = "";
    public String deskripsi = "";
    /** Nama berkas foto di penyimpanan. */
    public String foto = "";
    /** Lokasi lengkap berkas foto (diisi oleh lapisan API). */
    public String fotoUrl = "";
    public double latitude;
    public double longitude;
    public String alamat = "";
    public String status = "";
    public String createdAt = "";
    public List<RiwayatStatus> riwayat = new ArrayList<>();
}
