package com.example.barangrusak;

public class UserModel {
    public String email;
    public String nama;
    public long nik;
    public String password;
    public String role;
    public boolean isRegistered;
    public String path_foto;

    public UserModel() {}

    public UserModel(String email, String nama, long nik, String password, String role, boolean isRegistered, String path_foto) {
        this.email = email;
        this.nama = nama;
        this.nik = nik;
        this.password = password;
        this.role = role;
        this.isRegistered = isRegistered;
        this.path_foto = path_foto;
    }
}