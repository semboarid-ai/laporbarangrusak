package com.example.barangrusak;

import android.Manifest;
import android.app.Activity;
import android.app.ProgressDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.*;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;

public class TambahBarangActivity extends AppCompatActivity {

    private EditText etNama, etLokasi, etKeterangan, etKodeQR;
    private ImageView imgPreview, btnBack;
    private Button btnPilihGambar, btnSimpan;
    private Uri imageUri = null;
    private File imageFile = null;

    private static final int REQ_CAMERA = 1;
    private static final int REQ_GALLERY = 2;

    private DatabaseReference dbRef;
    private boolean isProcessing = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tambah_barang);

        // Init views
        etNama = findViewById(R.id.etNama);
        etLokasi = findViewById(R.id.etLokasi);
        etKeterangan = findViewById(R.id.etKeterangan);
        etKodeQR = findViewById(R.id.etKodeQR);
        imgPreview = findViewById(R.id.imgPreview);
        btnPilihGambar = findViewById(R.id.btnPilihGambar);
        btnSimpan = findViewById(R.id.btnSimpan);
        btnBack = findViewById(R.id.btnBack);

        dbRef = FirebaseDatabase.getInstance().getReference("barang");

        // Set listeners
        btnPilihGambar.setOnClickListener(v -> pilihGambarDialog());
        btnSimpan.setOnClickListener(v -> cekKodeQR());
        btnBack.setOnClickListener(v -> finish());
    }

    // Validasi QR unik sebelum simpan
    private void cekKodeQR() {
        if (isProcessing) return;

        String kodeQR = etKodeQR.getText().toString().trim();
        if (kodeQR.isEmpty()) {
            Toast.makeText(this, "Kode QR wajib diisi", Toast.LENGTH_SHORT).show();
            return;
        }

        isProcessing = true;
        btnSimpan.setEnabled(false);

        dbRef.child(kodeQR).get().addOnSuccessListener(snapshot -> {
            if (snapshot.exists()) {
                Toast.makeText(this, "Kode QR sudah digunakan!", Toast.LENGTH_LONG).show();
                resetProcessing();
            } else simpanBarang();
        }).addOnFailureListener(e -> {
            Toast.makeText(this, "Error Firebase: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            resetProcessing();
        });
    }

    private void resetProcessing() {
        isProcessing = false;
        btnSimpan.setEnabled(true);
    }

    // Pilih foto kamera atau galeri
    private void pilihGambarDialog() {
        String[] opsi = {"Ambil Foto", "Pilih dari Galeri"};
        new android.app.AlertDialog.Builder(this)
                .setTitle("Pilih Gambar")
                .setItems(opsi, (d, which) -> {
                    if (which == 0) ambilFotoKamera(); else pilihDariGaleri();
                }).show();
    }

    private void ambilFotoKamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, REQ_CAMERA);
            return;
        }
        startActivityForResult(new Intent(MediaStore.ACTION_IMAGE_CAPTURE), REQ_CAMERA);
    }

    private void pilihDariGaleri() {
        startActivityForResult(new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI), REQ_GALLERY);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != Activity.RESULT_OK || data == null) return;

        if (requestCode == REQ_CAMERA) {
            Bitmap bmp = (Bitmap) data.getExtras().get("data");
            imgPreview.setImageBitmap(bmp);
            imageFile = bitmapToFile(bmp);

        } else if (requestCode == REQ_GALLERY) {
            imageUri = data.getData();
            imgPreview.setImageURI(imageUri);
            imageFile = getFileFromUri(imageUri);
        }
    }

    // Convert bitmap ke file
    private File bitmapToFile(Bitmap bitmap) {
        File file = new File(getCacheDir(), "foto_barang.jpg");
        try (FileOutputStream fos = new FileOutputStream(file)) {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos);
        } catch (Exception e) { e.printStackTrace(); }
        return file;
    }

    // Uri → File
    private File getFileFromUri(Uri uri) {
        try (InputStream is = getContentResolver().openInputStream(uri);
             FileOutputStream os = new FileOutputStream(new File(getCacheDir(), "gambar_temp.jpg"))) {
            byte[] buf = new byte[4096]; int read;
            while ((read = is.read(buf)) != -1) os.write(buf, 0, read);
            return new File(getCacheDir(), "gambar_temp.jpg");
        } catch (Exception e) { e.printStackTrace(); return null; }
    }

    // Simpan data & upload gambar
    private void simpanBarang() {
        String nama = etNama.getText().toString().trim();
        String lokasi = etLokasi.getText().toString().trim();
        String ket = etKeterangan.getText().toString().trim();
        String kodeQR = etKodeQR.getText().toString().trim();

        if (nama.isEmpty() || lokasi.isEmpty() || ket.isEmpty() || kodeQR.isEmpty()) {
            Toast.makeText(this, "Semua field wajib diisi", Toast.LENGTH_SHORT).show();
            resetProcessing();
            return;
        }

        ProgressDialog pd = ProgressDialog.show(this, "Uploading...", "Mengunggah gambar dan menyimpan data", true, false);

        new Thread(() -> {
            try {
                String pathGambar = imageFile != null ? uploadGambarKeSupabase(imageFile, kodeQR) : "";

                Barang barang = new Barang(nama, lokasi, ket, kodeQR, pathGambar);
                dbRef.child(kodeQR).setValue(barang);

                runOnUiThread(() -> {
                    pd.dismiss();
                    Toast.makeText(this, "Barang berhasil ditambahkan", Toast.LENGTH_SHORT).show();
                    resetProcessing();
                    finish();
                });
            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> {
                    pd.dismiss();
                    Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    resetProcessing();
                });
            }
        }).start();
    }

    // Upload file ke Supabase, return path
    private String uploadGambarKeSupabase(File file, String kodeQR) throws IOException {
        String boundary = "----BarangFormBoundary" + System.currentTimeMillis();
        URL url = new URL("https://iwansihite.pythonanywhere.com/upload/barang");
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setUseCaches(false);
        conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);

        OutputStream output = conn.getOutputStream();
        String namaFile = kodeQR + ".jpg";

        output.write(("--" + boundary + "\r\n").getBytes());
        output.write(("Content-Disposition: form-data; name=\"file\"; filename=\"" + namaFile + "\"\r\n").getBytes());
        output.write("Content-Type: image/jpeg\r\n\r\n".getBytes());

        try (InputStream is = new FileInputStream(file)) {
            byte[] buf = new byte[4096]; int len;
            while ((len = is.read(buf)) != -1) output.write(buf, 0, len);
        }

        output.write(("\r\n--" + boundary + "--\r\n").getBytes());
        output.flush();
        output.close();

        InputStream response = conn.getInputStream();
        StringBuilder sb = new StringBuilder();
        int ch; while ((ch = response.read()) != -1) sb.append((char) ch);

        JSONObject json = null;
        try {
            json = new JSONObject(sb.toString());
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }
        try {
            return json.getString("path_file");
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }
    }
}