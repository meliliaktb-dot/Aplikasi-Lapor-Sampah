package com.laporsampah.app.util;

public final class Constants {
    private Constants() {}

    public static final String ROLE_MASYARAKAT = "masyarakat";
    public static final String ROLE_ADMIN = "admin";

    public static final String STATUS_MENUNGGU = "Menunggu";
    public static final String STATUS_DIPROSES = "Diproses";
    public static final String STATUS_SELESAI = "Selesai";
    public static final String STATUS_DITOLAK = "Ditolak";

    public static final String[] SEMUA_STATUS = {
            STATUS_MENUNGGU, STATUS_DIPROSES, STATUS_SELESAI, STATUS_DITOLAK
    };

    public static final String EXTRA_ID_LAPORAN = "id_laporan";
}
