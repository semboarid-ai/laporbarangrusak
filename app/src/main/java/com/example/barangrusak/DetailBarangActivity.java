package com.example.barangrusak;

import android.content.Intent;
import android.os.AsyncTask;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.database.*;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.*;

public class DetailBarangActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private ImageView imgBarang;
    private TextView tvNamaBarang, tvLokasi, tvKeterangan;
    private Button btnLaporkanKerusakan;
    private RecyclerView recyclerLaporanBarang;

    private DatabaseReference dbRef;
    private List<Laporan> laporanList = new ArrayList<>();
    private LaporanAdapter adapter;

    private String idBarang;
    private String namaBarangGlobal = "";

    private final String BASE_API = "https://iwansihite.pythonanywhere.com/public-url/";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail_barang);

        bindViews();
        setupRecycler();

        idBarang = getIntent().getStringExtra("id_barang");
        if (idBarang == null) {
            Toast.makeText(this, "id barang tidak ditemukan", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        dbRef = FirebaseDatabase.getInstance().getReference();

        btnBack.setOnClickListener(v -> finish());

        btnLaporkanKerusakan.setOnClickListener(v -> {
            Intent intent = new Intent(this, FormLaporanActivity.class);
            intent.putExtra("id_barang", idBarang);
            startActivity(intent);
        });

        loadBarangDetail();
        loadLaporanBarang();
    }

    private void bindViews() {
        btnBack = findViewById(R.id.btnBack);
        imgBarang = findViewById(R.id.imgBarang);
        tvNamaBarang = findViewById(R.id.tvNamaBarang);
        tvLokasi = findViewById(R.id.tvLokasi);
        tvKeterangan = findViewById(R.id.tvKeterangan);
        btnLaporkanKerusakan = findViewById(R.id.btnLaporkanKerusakan);
        recyclerLaporanBarang = findViewById(R.id.recyclerLaporanBarang);
    }

    private void setupRecycler() {
        adapter = new LaporanAdapter(laporanList, laporan -> {
            Intent intent = new Intent(this, DetailLaporanActivity.class);
            intent.putExtra("id_laporan", laporan.getId());
            intent.putExtra("id_barang", laporan.getId_barang());
            startActivity(intent);
        });
        recyclerLaporanBarang.setLayoutManager(new LinearLayoutManager(this));
        recyclerLaporanBarang.setAdapter(adapter);
    }

    // fetch file url dari backend supabase
    private void fetchPublicUrl(String pathFile, PublicUrlCallback callback) {
        AsyncTask.execute(() -> {
            try {
                URL url = new URL(BASE_API + pathFile);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");

                BufferedReader r = new BufferedReader(
                        new InputStreamReader(conn.getInputStream())
                );
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = r.readLine()) != null) sb.append(line);

                JSONObject obj = new JSONObject(sb.toString());
                String urlImg = obj.optString("url", null);

                runOnUiThread(() -> callback.onResult(urlImg));

            } catch (Exception e) {
                runOnUiThread(() -> callback.onResult(null));
            }
        });
    }

    private interface PublicUrlCallback {
        void onResult(String url);
    }

    // load detail barang
    private void loadBarangDetail() {
        dbRef.child("barang").child(idBarang)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot s) {
                        if (!s.exists()) {
                            Toast.makeText(DetailBarangActivity.this, "barang tidak ditemukan", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        namaBarangGlobal = s.child("nama").getValue(String.class);
                        String lokasi = s.child("lokasi").getValue(String.class);
                        String ket = s.child("keterangan").getValue(String.class);
                        String pathGambar = s.child("path_gambar").getValue(String.class);

                        tvNamaBarang.setText(namaBarangGlobal);
                        tvLokasi.setText("lokasi: " + lokasi);
                        tvKeterangan.setText("keterangan: " + ket);

                        if (pathGambar != null && !pathGambar.isEmpty()) {
                            fetchPublicUrl(pathGambar, url -> {
                                if (url != null) {
                                    Glide.with(DetailBarangActivity.this)
                                            .load(url)
                                            .placeholder(R.color.green_primary)
                                            .error(R.color.purple_accent)
                                            .centerCrop()
                                            .into(imgBarang);
                                }
                            });
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(DetailBarangActivity.this, "gagal memuat detail barang", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // load laporan berdasarkan id barang
    private void loadLaporanBarang() {
        dbRef.child("laporan").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snap) {
                laporanList.clear();

                for (DataSnapshot d : snap.getChildren()) {
                    Laporan lap = d.getValue(Laporan.class);

                    if (lap != null && idBarang.equals(lap.getId_barang())) {
                        lap.setId(d.getKey());
                        lap.setNama_barang(namaBarangGlobal);
                        laporanList.add(lap);
                    }
                }

                // sort tanggal terbaru
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                Collections.sort(laporanList, (a, b) -> {
                    try {
                        return sdf.parse(b.getTanggal()).compareTo(sdf.parse(a.getTanggal()));
                    } catch (Exception e) {
                        return 0;
                    }
                });

                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(DetailBarangActivity.this, "gagal memuat laporan", Toast.LENGTH_SHORT).show();
            }
        });
    }
}