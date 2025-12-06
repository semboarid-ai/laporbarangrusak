package com.example.barangrusak;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.database.*;

import org.json.JSONObject;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;

public class AdminDetailBarangActivity extends AppCompatActivity {

    private ImageView imgBarang;
    private TextView tvNama, tvLokasi, tvKeterangan;
    private Button btnEdit, btnHapus, btnQr;
    private ImageButton btnBack;
    private RecyclerView rvLaporan;

    private String idBarang;
    private Barang barangData;

    private DatabaseReference barangRef, laporanRef;
    private ArrayList<Laporan> laporanList = new ArrayList<>();
    private AdapterLaporanBarang laporanAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_detail_barang);

        idBarang = getIntent().getStringExtra("id_barang");
        if (idBarang == null || idBarang.isEmpty()) {
            Toast.makeText(this, "ID barang invalid.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        imgBarang = findViewById(R.id.imgBarangDetail);
        tvNama = findViewById(R.id.tvNamaDetail);
        tvLokasi = findViewById(R.id.tvLokasiDetail);
        tvKeterangan = findViewById(R.id.tvKeteranganDetail);

        btnEdit = findViewById(R.id.btnEditBarang);
        btnHapus = findViewById(R.id.btnHapusBarang);
        btnBack = findViewById(R.id.btnBack);
        btnQr = findViewById(R.id.btnQrBarang);

        rvLaporan = findViewById(R.id.rvLaporanBarang);
        rvLaporan.setLayoutManager(new LinearLayoutManager(this));

        laporanAdapter = new AdapterLaporanBarang(this, laporanList);
        rvLaporan.setAdapter(laporanAdapter);

        barangRef = FirebaseDatabase.getInstance().getReference("barang").child(idBarang);
        laporanRef = FirebaseDatabase.getInstance().getReference("laporan");

        loadDetailBarang();
        loadLaporanBarang();

        btnEdit.setOnClickListener(v -> {
            Intent i = new Intent(this, EditBarangActivity.class);
            i.putExtra("id_barang", idBarang);
            startActivity(i);
        });
        btnHapus.setOnClickListener(v -> konfirmasiHapus());
        btnBack.setOnClickListener(v -> finish());
        btnQr.setOnClickListener(v -> {
            if (barangData != null && barangData.getKode_qr() != null)
                tampilkanQrGenerate(barangData.getKode_qr());
            else Toast.makeText(this, "Kode QR tidak tersedia", Toast.LENGTH_SHORT).show();
        });
    }


    private void loadDetailBarang() {
        barangRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                barangData = snapshot.getValue(Barang.class);
                if (barangData == null) return;

                tvNama.setText(barangData.getNama() != null ? barangData.getNama() : "-");
                tvLokasi.setText("Lokasi: " + (barangData.getLokasi() != null ? barangData.getLokasi() : "-"));
                tvKeterangan.setText("Keterangan: " + (barangData.getKeterangan() != null ? barangData.getKeterangan() : "-"));

                if (barangData.getPath_gambar() != null && !barangData.getPath_gambar().isEmpty()) {
                    ambilPublicUrl(barangData.getPath_gambar(), url -> {
                        try {
                            Glide.with(AdminDetailBarangActivity.this)
                                    .load(url)
                                    .placeholder(R.color.gray_light)
                                    .into(imgBarang);
                        } catch (Exception e) { e.printStackTrace(); }
                    });
                } else {
                    imgBarang.setImageResource(R.color.gray_light);
                }
            }

            @Override public void onCancelled(@NonNull DatabaseError error) { }
        });
    }


    private void loadLaporanBarang() {
        laporanRef.orderByChild("id_barang").equalTo(idBarang)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {

                        laporanList.clear();

                        for (DataSnapshot data : snapshot.getChildren()) {
                            Laporan lap = data.getValue(Laporan.class);
                            if (lap != null) {
                                lap.setId(data.getKey());
                                laporanList.add(lap);
                            }
                        }

                        laporanAdapter.notifyDataSetChanged();
                    }

                    @Override public void onCancelled(@NonNull DatabaseError error) { }
                });
    }


    private void konfirmasiHapus() {
        new AlertDialog.Builder(this)
                .setTitle("Hapus Barang")
                .setMessage("Yakin ingin menghapus barang dan semua laporannya?")
                .setPositiveButton("Ya", (d, w) -> hapusBarangLengkap())
                .setNegativeButton("Batal", null)
                .show();
    }


    private void hapusBarangLengkap() {

        // 1. Hapus foto barang
        try {
            if (barangData != null) hapusFileSupabase(barangData.getPath_gambar());
        } catch (Exception e) { e.printStackTrace(); }

        // 2. Hapus laporan terkait
        for (Laporan lap : laporanList) {
            try {
                hapusFileSupabase(lap.getPath_foto());
            } catch (Exception e) { e.printStackTrace(); }
            if (lap.getId() != null) laporanRef.child(lap.getId()).removeValue();
        }

        // 3. Hapus data barang di RTDB
        barangRef.removeValue();

        Toast.makeText(this, "Barang berhasil dihapus", Toast.LENGTH_LONG).show();
        finish();
    }


    // Supabase Helper: ambil URL
    private void ambilPublicUrl(String path, SupabaseCallback callback) {

        new Thread(() -> {
            HttpURLConnection conn = null;
            BufferedReader rd = null;
            try {
                URL url = new URL("https://iwansihite.pythonanywhere.com/public-url/" + Uri.encode(path));
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);

                int code = conn.getResponseCode();
                InputStream is = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
                rd = new BufferedReader(new InputStreamReader(is));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = rd.readLine()) != null) sb.append(line);

                JSONObject json = new JSONObject(sb.toString());
                String hasil = json.optString("url", null);

                if (hasil != null) {
                    runOnUiThread(() -> callback.onResult(hasil));
                }
            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                try { if (rd != null) rd.close(); } catch (Exception ignored) {}
                if (conn != null) conn.disconnect();
            }
        }).start();
    }


    // Supabase Helper: hapus file
    private void hapusFileSupabase(String path) {

        if (path == null || path.isEmpty()) return;

        new Thread(() -> {
            HttpURLConnection conn = null;
            OutputStream os = null;
            BufferedReader rd = null;
            try {
                URL url = new URL("https://iwansihite.pythonanywhere.com/delete");
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("DELETE");
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.setDoOutput(true);

                JSONObject obj = new JSONObject();
                obj.put("path_file", path);

                os = conn.getOutputStream();
                os.write(obj.toString().getBytes("UTF-8"));
                os.flush();

                int code = conn.getResponseCode();
                // consume response
                InputStream is = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
                rd = new BufferedReader(new InputStreamReader(is));
                while (rd.readLine() != null) { /* drain */ }

            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                try { if (os != null) os.close(); } catch (Exception ignored) {}
                try { if (rd != null) rd.close(); } catch (Exception ignored) {}
                if (conn != null) conn.disconnect();
            }
        }).start();
    }

    private void tampilkanQrGenerate(String kodeBarang) {
        try {
            int size = 800;

            com.google.zxing.Writer writer = new com.google.zxing.qrcode.QRCodeWriter();
            com.google.zxing.common.BitMatrix bitMatrix =
                    writer.encode(kodeBarang, com.google.zxing.BarcodeFormat.QR_CODE, size, size);

            Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565);

            for (int x = 0; x < size; x++) {
                for (int y = 0; y < size; y++) {
                    bmp.setPixel(x, y, bitMatrix.get(x, y) ? Color.BLACK : Color.WHITE);
                }
            }

            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            builder.setTitle("QR Barang: " + kodeBarang);

            ImageView qrView = new ImageView(this);
            qrView.setPadding(30, 30, 30, 30);
            qrView.setImageBitmap(bmp);

            builder.setView(qrView);

            builder.setPositiveButton("Tutup", null);
            builder.setNegativeButton("Simpan", (d, w) -> {
                String namaFile = barangData != null && barangData.getNama() != null
                        ? barangData.getNama().replace(" ", "_") : "qr_barang";
                simpanQrKeGallery(bmp, namaFile);
            });
            builder.setNeutralButton("Share", (d, w) -> {
                shareQr(bmp);
            });
            builder.show();

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Gagal generate QR", Toast.LENGTH_SHORT).show();
        }
    }

    private void simpanQrKeGallery(Bitmap bmp, String fileName) {
        OutputStream fos = null;
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName + ".png");
                values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/QRBarang");

                Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                if (uri == null) {
                    Toast.makeText(this, "Gagal membuat file di MediaStore", Toast.LENGTH_SHORT).show();
                    return;
                }
                fos = getContentResolver().openOutputStream(uri);
                if (fos == null) {
                    Toast.makeText(this, "Gagal membuka stream untuk menyimpan", Toast.LENGTH_SHORT).show();
                    return;
                }
            } else {
                String path = android.os.Environment.getExternalStoragePublicDirectory(
                        android.os.Environment.DIRECTORY_PICTURES
                ).toString() + "/QRBarang";

                File dir = new File(path);
                if (!dir.exists() && !dir.mkdirs()) {
                    Toast.makeText(this, "Gagal membuat folder penyimpanan", Toast.LENGTH_SHORT).show();
                    return;
                }

                File file = new File(dir, fileName + ".png");
                fos = new FileOutputStream(file);
            }

            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.flush();
            Toast.makeText(this, "QR berhasil disimpan di folder Pictures/QRBarang", Toast.LENGTH_LONG).show();

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Gagal menyimpan QR: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        } finally {
            try { if (fos != null) fos.close(); } catch (Exception ignored) {}
        }
    }

    private void shareQr(Bitmap bmp) {
        try {
            // SIMPAN KE INTERNAL CACHE
            File cachePath = new File(getCacheDir(), "qr_share.png");
            FileOutputStream fos = new FileOutputStream(cachePath);
            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.close();

            // AMBIL URI DARI FILEPROVIDER
            Uri uri = androidx.core.content.FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".provider",
                    cachePath
            );

            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("image/png");
            shareIntent.putExtra(Intent.EXTRA_STREAM, uri);
            shareIntent.putExtra(Intent.EXTRA_TEXT, "QR Barang: " + (barangData != null && barangData.getNama() != null ? barangData.getNama() : ""));

            // WAJIB: IZINKAN APLIKASI LAIN BACA FILE
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            shareIntent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);

            startActivity(Intent.createChooser(shareIntent, "Share QR Code"));

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Gagal share QR: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    interface SupabaseCallback {
        void onResult(String url);
    }
}