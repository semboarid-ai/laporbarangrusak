package com.example.barangrusak;

import android.os.Bundle;
import android.util.Log;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class DetailLaporanActivity extends AppCompatActivity {

    private ImageView imgLaporan, btnBack;
    private TextView tvNamaBarang, tvTanggal, tvDeskripsi, tvStatus, tvTanggapan;
    private DatabaseReference dbRef;

    private static final String TAG = "DetailLaporan";
    private static final String PYTHON_API_URL = "https://iwansihite.pythonanywhere.com/public-url/";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail_laporan);

        imgLaporan = findViewById(R.id.imgLaporan);
        btnBack = findViewById(R.id.btnBack);
        tvNamaBarang = findViewById(R.id.tvNamaBarang);
        tvTanggal = findViewById(R.id.tvTanggal);
        tvDeskripsi = findViewById(R.id.tvDeskripsi);
        tvStatus = findViewById(R.id.tvStatus);
        tvTanggapan = findViewById(R.id.tvTanggapan);

        dbRef = FirebaseDatabase.getInstance().getReference();

        btnBack.setOnClickListener(v -> finish());

        String idLaporan = getIntent().getStringExtra("id_laporan");
        if (idLaporan == null) {
            Toast.makeText(this, "ID laporan tidak ditemukan", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        loadLaporan(idLaporan);
    }

    private void loadLaporan(String idLaporan) {
        dbRef.child("laporan").child(idLaporan)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (!snapshot.exists()) {
                            Toast.makeText(DetailLaporanActivity.this, "Data laporan tidak ditemukan", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        String deskripsi = snapshot.child("deskripsi").getValue(String.class);
                        String tanggal = snapshot.child("tanggal").getValue(String.class);
                        String status = snapshot.child("status").getValue(String.class);
                        String tanggapan = snapshot.child("tanggapan_admin").getValue(String.class);
                        String idBarang = snapshot.child("id_barang").getValue(String.class);
                        String pathFoto = snapshot.child("path_foto").getValue(String.class);

                        tvDeskripsi.setText("Deskripsi: " + deskripsi);
                        tvTanggal.setText("Tanggal: " + tanggal);
                        tvStatus.setText("Status: " + status);
                        tvTanggapan.setText("Tanggapan: " + (tanggapan == null || tanggapan.isEmpty() ? "-" : tanggapan));

                        // Ambil URL via Python API
                        if (pathFoto != null && !pathFoto.isEmpty()) {
                            fetchPublicUrl(pathFoto);
                        }

                        if (idBarang != null && !idBarang.isEmpty()) {
                            loadBarang(idBarang);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(DetailLaporanActivity.this, "Gagal memuat laporan", Toast.LENGTH_SHORT).show();
                        Log.e(TAG, "onCancelled: " + error.getMessage());
                    }
                });
    }

    private void loadBarang(String idBarang) {
        dbRef.child("barang").child(idBarang)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            String namaBarang = snapshot.child("nama").getValue(String.class);
                            tvNamaBarang.setText(namaBarang != null ? namaBarang : "Barang tidak diketahui");
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });
    }

    private void fetchPublicUrl(String pathFile) {
        new Thread(() -> {
            try {
                URL url = new URL(PYTHON_API_URL + pathFile);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);

                int code = conn.getResponseCode();
                if (code == 200) {
                    BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line);
                    br.close();

                    JSONObject obj = new JSONObject(sb.toString());
                    String publicUrl = obj.optString("url", null);
                    if (publicUrl != null) {
                        runOnUiThread(() -> Glide.with(DetailLaporanActivity.this)
                                .load(publicUrl)
                                .fitCenter()
                                .placeholder(R.drawable.profil_icon)
                                .error(R.drawable.home_icon)
                                .into(imgLaporan));
                    }
                } else {
                    Log.e(TAG, "Gagal fetch public URL, code: " + code);
                }
            } catch (Exception e) {
                Log.e(TAG, "fetchPublicUrl error: " + e.getMessage());
            }
        }).start();
    }
}