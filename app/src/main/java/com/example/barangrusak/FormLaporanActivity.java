package com.example.barangrusak;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;

import okhttp3.*;
import okio.BufferedSink;

import org.json.JSONObject;

public class FormLaporanActivity extends AppCompatActivity {

    private static final int REQUEST_GALLERY = 1;
    private static final int REQUEST_CAMERA = 2;
    private static final int REQUEST_PERMISSIONS = 100;

    private EditText etDeskripsi;
    private ImageView imgPreview;
    private Button btnPilihFoto, btnAmbilFoto, btnKirimLaporan;
    private ImageButton btnBack;
    private Uri imageUri;
    private String fotoUrl = null;

    private DatabaseReference dbRef;
    private String idBarang, idPelapor;

    private boolean isSending = false; // ============== ANTI DOUBLE SUBMIT

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_form_laporan);

        etDeskripsi = findViewById(R.id.etDeskripsi);
        imgPreview = findViewById(R.id.imgPreview);
        btnPilihFoto = findViewById(R.id.btnPilihFoto);
        btnAmbilFoto = findViewById(R.id.btnAmbilFoto);
        btnKirimLaporan = findViewById(R.id.btnKirimLaporan);
        btnBack = findViewById(R.id.btnBack);

        dbRef = FirebaseDatabase.getInstance().getReference("laporan");

        idBarang = getIntent().getStringExtra("id_barang");
        if (idBarang == null) idBarang = "";

        SharedPreferences prefs = getSharedPreferences("UserData", MODE_PRIVATE);
        idPelapor = prefs.getString("uid", null);
        if (idPelapor == null) {
            Toast.makeText(this, "Silakan login terlebih dahulu", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Permission
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                        != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA, Manifest.permission.READ_EXTERNAL_STORAGE},
                    REQUEST_PERMISSIONS);
        }

        btnBack.setOnClickListener(v -> finish());
        btnPilihFoto.setOnClickListener(v -> openGallery());
        btnAmbilFoto.setOnClickListener(v -> openCamera());
        btnKirimLaporan.setOnClickListener(v -> kirimLaporan());
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, REQUEST_GALLERY);
    }

    private void openCamera() {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        startActivityForResult(intent, REQUEST_CAMERA);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == Activity.RESULT_OK && data != null) {
            if (requestCode == REQUEST_GALLERY) {
                imageUri = data.getData();
                imgPreview.setImageURI(imageUri);
                imgPreview.setVisibility(ImageView.VISIBLE);
            } else if (requestCode == REQUEST_CAMERA) {
                Bitmap photo = (Bitmap) data.getExtras().get("data");
                imageUri = bitmapToUri(photo);
                imgPreview.setImageURI(imageUri);
                imgPreview.setVisibility(ImageView.VISIBLE);
            }
        }
    }

    private Uri bitmapToUri(Bitmap bitmap) {
        try {
            File file = new File(getCacheDir(), "captured_" + System.currentTimeMillis() + ".jpg");
            FileOutputStream fos = new FileOutputStream(file);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos);
            fos.flush();
            fos.close();
            return Uri.fromFile(file);
        } catch (IOException e) {
            return null;
        }
    }

    /** ==========================
     *  Kirim Laporan (Anti Double Click)
     *  ========================== */
    private void kirimLaporan() {

        if (isSending) {
            Toast.makeText(this, "Laporan sedang dikirim...", Toast.LENGTH_SHORT).show();
            return;
        }

        String deskripsi = etDeskripsi.getText().toString().trim();

        if (deskripsi.isEmpty()) {
            Toast.makeText(this, "Deskripsi tidak boleh kosong", Toast.LENGTH_SHORT).show();
            return;
        }
        if (imageUri == null) {
            Toast.makeText(this, "Silakan pilih atau ambil foto", Toast.LENGTH_SHORT).show();
            return;
        }

        // Lock tombol
        isSending = true;
        btnKirimLaporan.setEnabled(false);
        btnKirimLaporan.setText("Mengirim...");

        uploadFotoKeSupabase(imageUri, deskripsi);
    }

    private void uploadFotoKeSupabase(Uri imageUri, String deskripsi) {
        OkHttpClient client = new OkHttpClient();

        try {
            InputStream inputStream = getContentResolver().openInputStream(imageUri);
            if (inputStream == null) {
                resetSubmitButton();
                Toast.makeText(this, "Gagal membaca file gambar", Toast.LENGTH_SHORT).show();
                return;
            }

            RequestBody fileBody = new InputStreamRequestBody("image/jpeg", inputStream);
            String fileName = "laporan_" + System.currentTimeMillis() + ".jpg";

            MultipartBody requestBody = new MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("file", fileName, fileBody)
                    .build();

            Request request = new Request.Builder()
                    .url("https://iwansihite.pythonanywhere.com/upload/laporan")
                    .post(requestBody)
                    .build();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(@NonNull Call call, @NonNull IOException e) {
                    Log.e("UPLOAD_ERROR", "Upload gagal", e);
                    runOnUiThread(() -> {
                        resetSubmitButton();
                        Toast.makeText(FormLaporanActivity.this,
                                "Gagal upload foto: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
                }

                @Override
                public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                    if (!response.isSuccessful()) {
                        runOnUiThread(() -> {
                            resetSubmitButton();
                            Toast.makeText(FormLaporanActivity.this,
                                    "Upload gagal: " + response.message(), Toast.LENGTH_SHORT).show();
                        });
                        return;
                    }

                    try {
                        String resp = response.body().string();
                        JSONObject json = new JSONObject(resp);
                        String pathFile = json.getString("path_file");

                        fotoUrl = pathFile;
                        simpanKeFirebase(deskripsi, fotoUrl);

                    } catch (Exception e) {
                        runOnUiThread(() -> {
                            resetSubmitButton();
                            Toast.makeText(FormLaporanActivity.this,
                                    "Error parsing response", Toast.LENGTH_SHORT).show();
                        });
                    }
                }
            });

        } catch (Exception e) {
            resetSubmitButton();
            Toast.makeText(this, "Kesalahan file: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void simpanKeFirebase(String deskripsi, String fotoUrl) {
        String idLaporan = dbRef.push().getKey();
        String tanggal = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

        Map<String, Object> data = new HashMap<>();
        data.put("id_barang", idBarang);
        data.put("id_pelapor", idPelapor);
        data.put("deskripsi", deskripsi);
        data.put("path_foto", fotoUrl);
        data.put("status", "Menunggu");
        data.put("tanggal", tanggal);
        data.put("tanggapan_admin", "");

        dbRef.child(idLaporan).setValue(data).addOnCompleteListener(task -> {
            runOnUiThread(() -> {
                if (task.isSuccessful()) {
                    Toast.makeText(this, "Laporan berhasil dikirim", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    resetSubmitButton();
                    Toast.makeText(this, "Gagal simpan laporan", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    /** ==========================
     *  Reset tombol jika error
     *  ========================== */
    private void resetSubmitButton() {
        isSending = false;
        btnKirimLaporan.setEnabled(true);
        btnKirimLaporan.setText("Kirim Laporan");
    }

    /** ==========================
     *  Helper Upload InputStream
     *  ========================== */
    public static class InputStreamRequestBody extends RequestBody {
        private final String contentType;
        private final InputStream inputStream;

        public InputStreamRequestBody(String contentType, InputStream inputStream) {
            this.contentType = contentType;
            this.inputStream = inputStream;
        }

        @Nullable
        @Override
        public MediaType contentType() {
            return MediaType.parse(contentType);
        }

        @Override
        public void writeTo(BufferedSink sink) throws IOException {
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                sink.write(buffer, 0, bytesRead);
            }
            inputStream.close();
        }
    }
}