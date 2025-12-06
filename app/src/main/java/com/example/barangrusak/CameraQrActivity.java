package com.example.barangrusak;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.journeyapps.barcodescanner.CaptureManager;
import com.journeyapps.barcodescanner.DecoratedBarcodeView;

public class CameraQrActivity extends AppCompatActivity {

    private static final int CAMERA_PERMISSION_CODE = 200;

    private CaptureManager capture;
    private DecoratedBarcodeView barcodeScannerView;
    private TextView txtResult;
    private EditText etKodeManual;
    private Button btnCariBarang;
    private ImageButton btnBack;

    private DatabaseReference dbRef;
    private boolean isScanned = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_camera_qr);

        barcodeScannerView = findViewById(R.id.barcode_scanner);
        txtResult = findViewById(R.id.txtResult);
        etKodeManual = findViewById(R.id.etKodeManual);
        btnCariBarang = findViewById(R.id.btnCariBarang);
        btnBack = findViewById(R.id.btnBack);

        dbRef = FirebaseDatabase.getInstance().getReference("barang");

        // Tombol kembali
        btnBack.setOnClickListener(v -> {
            Intent intent = new Intent(CameraQrActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
        });

        // Cek izin kamera
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION_CODE);
        } else {
            startScanner(savedInstanceState);
        }

        // Tombol cari manual
        btnCariBarang.setOnClickListener(v -> {
            String kode = etKodeManual.getText().toString().trim();
            if (kode.isEmpty()) {
                Toast.makeText(this, "Masukkan kode barang terlebih dahulu", Toast.LENGTH_SHORT).show();
            } else {
                cariBarang(kode);
            }
        });
    }

    private void startScanner(Bundle savedInstanceState) {
        capture = new CaptureManager(this, barcodeScannerView);
        capture.initializeFromIntent(getIntent(), savedInstanceState);
        capture.decode();

        barcodeScannerView.decodeContinuous(result -> runOnUiThread(() -> {
            if (isScanned) return;
            String hasil = result.getText();
            if (hasil != null && !hasil.isEmpty()) {
                isScanned = true;
                txtResult.setText("Hasil QR: " + hasil);
                cariBarang(hasil);
            }
        }));
    }

    private void cariBarang(String kode) {
        dbRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                boolean found = false;
                for (DataSnapshot data : snapshot.getChildren()) {
                    String kodeQr = data.child("kode_qr").getValue(String.class);
                    if (kodeQr != null && kodeQr.equalsIgnoreCase(kode)) {
                        found = true;
                        String idBarang = data.getKey();
                        Intent intent = new Intent(CameraQrActivity.this, DetailBarangActivity.class);
                        intent.putExtra("id_barang", idBarang);
                        startActivity(intent);
                        finish();
                        break;
                    }
                }
                if (!found) {
                    Toast.makeText(CameraQrActivity.this, "Barang dengan kode " + kode + " tidak ditemukan", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(CameraQrActivity.this, "Gagal membaca data: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        isScanned = false;
        if (barcodeScannerView != null) barcodeScannerView.resume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (barcodeScannerView != null) barcodeScannerView.pause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (capture != null) capture.onDestroy();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startScanner(null);
            } else {
                Toast.makeText(this, "Izin kamera ditolak", Toast.LENGTH_SHORT).show();
                finish();
            }
        }
    }
}