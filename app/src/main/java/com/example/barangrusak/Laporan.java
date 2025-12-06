package com.example.barangrusak;

public class Laporan {
    private String id;
    private String id_barang;
    private String deskripsi;
    private String tanggal;
    private String status;
    private String tanggapan_admin;

    private String path_foto;       // path asli di Supabase
    private String foto_url;        // URL public dari backend Python
    private String id_pelapor;

    private String nama_barang;     // data tambahan dari tabel barang

    public Laporan() {}

    public Laporan(String id, String id_barang, String deskripsi, String tanggal,
                   String status, String tanggapan_admin, String path_foto,
                   String id_pelapor) {

        this.id = id;
        this.id_barang = id_barang;
        this.deskripsi = deskripsi;
        this.tanggal = tanggal;
        this.status = status;
        this.tanggapan_admin = tanggapan_admin;
        this.path_foto = path_foto;
        this.id_pelapor = id_pelapor;
    }

    public String getId() { return id; }
    public String getId_barang() { return id_barang; }
    public String getDeskripsi() { return deskripsi; }
    public String getTanggal() { return tanggal; }
    public String getStatus() { return status; }
    public String getTanggapan_admin() { return tanggapan_admin; }
    public String getPath_foto() { return path_foto; }
    public String getId_pelapor() { return id_pelapor; }
    public String getNama_barang() { return nama_barang; }

    public String getFoto_url() { return foto_url; }

    public void setId(String id) { this.id = id; }
    public void setNama_barang(String nama_barang) { this.nama_barang = nama_barang; }
    public void setFoto_url(String foto_url) { this.foto_url = foto_url; }
}