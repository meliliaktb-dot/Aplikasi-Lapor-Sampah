package com.laporsampah.app.data;

public class User {
    public int idUser;
    public String nama = "";
    public String email = "";
    public String noHp = "";
    public String role = "";
    public String createdAt = "";
    /** Hanya dipakai di lapisan database/server, tidak pernah dikirim ke JSON. */
    public String passwordHash = "";
}
