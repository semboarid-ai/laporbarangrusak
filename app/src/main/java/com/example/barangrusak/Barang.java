package com.example.barangrusak;

public class Barang {

    // ID dari key Firebase
    private String id;

    // Field sesuai RTDB
    private String nama;
    private String lokasi;
    private String keterangan;
    private String kode_qr;
    private String path_gambar;

    // kebutuhan aplikasi, agar tidak request terus menerus
    private String gambar_url;

    public String getGambar_url() { return gambar_url; }
    public void setGambar_url(String gambar_url) { this.gambar_url = gambar_url; }

    // Constructor kosong untuk Firebase
    public Barang() {}

    // Constructor tanpa id (saat tambah barang)
    public Barang(String nama, String lokasi, String keterangan,
                  String kode_qr, String path_gambar) {
        this.nama = nama;
        this.lokasi = lokasi;
        this.keterangan = keterangan;
        this.kode_qr = kode_qr;
        this.path_gambar = path_gambar;
    }

    // Constructor lengkap (saat load dari Firebase + Supabase URL)
    public Barang(String id, String nama, String lokasi, String keterangan,
                  String kode_qr, String path_gambar, String gambar_url) {
        this.id = id;
        this.nama = nama;
        this.lokasi = lokasi;
        this.keterangan = keterangan;
        this.kode_qr = kode_qr;
        this.path_gambar = path_gambar;
    }

    // Getter & Setter
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }

    public String getLokasi() { return lokasi; }
    public void setLokasi(String lokasi) { this.lokasi = lokasi; }

    public String getKeterangan() { return keterangan; }
    public void setKeterangan(String keterangan) { this.keterangan = keterangan; }

    public String getKode_qr() { return kode_qr; }
    public void setKode_qr(String kode_qr) { this.kode_qr = kode_qr; }

    public String getPath_gambar() { return path_gambar; }
    public void setPath_gambar(String path_gambar) { this.path_gambar = path_gambar; }
}