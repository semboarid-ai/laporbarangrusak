package com.example.barangrusak;

public class User {
    private String id;
    private String nama;
    private String email;
    private Long nik;
    private String password;
    private String path_foto;
    private String role;
    private boolean isRegistered;

    public User() {}

    public User(String id, String nama, String email, Long nik, String password, String path_foto, String role, boolean isRegistered) {
        this.id = id;
        this.nama = nama;
        this.email = email;
        this.nik = nik;
        this.password = password;
        this.path_foto = path_foto;
        this.role = role;
        this.isRegistered = isRegistered;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public Long getNik() { return nik; }
    public void setNik(Long nik) { this.nik = nik; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getPath_foto() { return path_foto; }
    public void setPath_foto(String path_foto) { this.path_foto = path_foto; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public boolean isIsRegistered() { return isRegistered; }
    public void setIsRegistered(boolean isRegistered) { this.isRegistered = isRegistered; }
}