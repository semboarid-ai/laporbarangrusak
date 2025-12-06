package com.example.barangrusak;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.widget.LinearLayout;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.database.Query;

public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "LoginActivity";

    private EditText etNik, etPassword;
    private LinearLayout btnLogin;
    private TextView tvRegister;
    private DatabaseReference usersRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);

        etNik = findViewById(R.id.etNik);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvRegister = findViewById(R.id.tvRegister);

        usersRef = FirebaseDatabase.getInstance().getReference("users");

        // Cek SharedPreferences
        SharedPreferences prefs = getSharedPreferences("UserData", MODE_PRIVATE);
        if (prefs.contains("nik")) {
            String savedNik = prefs.getString("nik", "");
            if (savedNik != null && !savedNik.isEmpty()) {
                Log.d(TAG, "Ditemukan saved nik: " + savedNik + " -> mengecek di DB");
                checkNikInDatabaseAndProceed(savedNik);
            }
        }

        btnLogin.setOnClickListener(v -> {
            String nik = etNik.getText().toString().trim();
            String password = etPassword.getText().toString().trim();

            if (nik.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Isi semua kolom!", Toast.LENGTH_SHORT).show();
                return;
            }

            // Login manual: cek nik + password di DB
            loginUser(nik, password);
        });

        tvRegister.setOnClickListener(v ->
                startActivity(new Intent(LoginActivity.this, RegisterActivity.class))
        );
    }

    private Query buildNikQuery(String nik) {
        nik = nik == null ? "" : nik.trim();
        if (nik.isEmpty()) {
            // query yang pasti tidak ada
            return usersRef.orderByChild("nik").equalTo("");
        }

        try {
            long nikLong = Long.parseLongSafe(nik);
            Log.d(TAG, "Mencari nik sebagai Long: " + nikLong);
            return usersRef.orderByChild("nik").equalTo(nikLong);
        } catch (NumberFormatException e) {
            // bukan angka, coba gunakan string
            Log.d(TAG, "Nik bukan angka, mencari sebagai String: " + nik);
            return usersRef.orderByChild("nik").equalTo(nik);
        }
    }

    private void checkNikInDatabaseAndProceed(String nik) {
        Query query = buildNikQuery(nik);
        query.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    // Ambil first matching user
                    for (DataSnapshot userSnap : snapshot.getChildren()) {
                        Object dbNikObj = userSnap.child("nik").getValue();
                        String dbNikStr = String.valueOf(dbNikObj);
                        Log.d(TAG, "Ditemukan userSnap: key=" + userSnap.getKey() + " nikDB=" + dbNikStr);

                        // double-check
                        if (dbNikStr.equals(String.valueOf(nik)) || dbNikStr.equals(String.valueOf(Long.parseLongSafe(nik)))) {
                            String uid = userSnap.getKey();
                            String nama = String.valueOf(userSnap.child("nama").getValue());
                            String role = String.valueOf(userSnap.child("role").getValue());
                            // Update SharedPreferences
                            SharedPreferences.Editor editor = getSharedPreferences("UserData", MODE_PRIVATE).edit();
                            editor.putString("uid", uid);
                            editor.putString("nik", dbNikStr);
                            editor.putString("nama", nama);
                            editor.putString("role", role);
                            editor.apply();

                            // Arahkan sesuai role terbaru dari DB
                            if ("admin".equalsIgnoreCase(role)) {
                                startActivity(new Intent(LoginActivity.this, MainAdminActivity.class));
                            } else {
                                startActivity(new Intent(LoginActivity.this, MainActivity.class));
                            }
                            finish();
                            return;
                        } else {
                            // kalau tidak cocok, lanjutkan loop
                            Log.d(TAG, "dbNikStr tidak cocok: " + dbNikStr + " vs input " + nik);
                        }
                    }
                    // loop selesai
                    Toast.makeText(LoginActivity.this, "Terjadi kesalahan saat membaca data user.", Toast.LENGTH_SHORT).show();
                } else {
                    // Nik tidak ditemukan = hapus saved prefs dan beri tahu user
                    SharedPreferences.Editor editor = getSharedPreferences("UserData", MODE_PRIVATE).edit();
                    editor.clear();
                    editor.apply();
                    Toast.makeText(LoginActivity.this, "Akun tidak ditemukan. Silakan login ulang.", Toast.LENGTH_LONG).show();
                    Log.d(TAG, "Snapshot tidak exist untuk nik: " + nik);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(LoginActivity.this, "Gagal mengakses database: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                Log.e(TAG, "onCancelled: " + error.getMessage());
            }
        });
    }

    private void loginUser(String nik, String password) {
        Query query = buildNikQuery(nik);
        query.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    boolean authenticated = false;
                    for (DataSnapshot userSnap : snapshot.getChildren()) {
                        Object dbNikObj = userSnap.child("nik").getValue();
                        String dbNik = String.valueOf(dbNikObj);
                        String dbPass = String.valueOf(userSnap.child("password").getValue());

                        Log.d(TAG, "cek user " + userSnap.getKey() + " nikDB=" + dbNik + " passDB=" + dbPass);

                        // bandingkan nik sebagai string supaya konsisten
                        if (dbNik.equals(String.valueOf(nik))) {
                            if (dbPass.equals(password)) {
                                authenticated = true;

                                String uid = userSnap.getKey();
                                String nama = String.valueOf(userSnap.child("nama").getValue());
                                String role = String.valueOf(userSnap.child("role").getValue());

                                // Simpan ke SharedPreferences
                                SharedPreferences.Editor editor = getSharedPreferences("UserData", MODE_PRIVATE).edit();
                                editor.putString("uid", uid);
                                editor.putString("nik", dbNik);
                                editor.putString("nama", nama);
                                editor.putString("role", role);
                                editor.apply();

                                Toast.makeText(LoginActivity.this, "Login berhasil!", Toast.LENGTH_SHORT).show();

                                if ("admin".equalsIgnoreCase(role)) {
                                    startActivity(new Intent(LoginActivity.this, MainAdminActivity.class));
                                } else {
                                    startActivity(new Intent(LoginActivity.this, MainActivity.class));
                                }

                                finish();
                            } else {
                                Toast.makeText(LoginActivity.this, "Password salah!", Toast.LENGTH_SHORT).show();
                            }
                            break;
                        } else {
                            Log.d(TAG, "nik pada DB tidak sama dengan input: dbNik=" + dbNik + " input=" + nik);
                        }
                    }

                    if (!authenticated) {
                        Log.d(TAG, "Query ada tapi autentikasi gagal untuk nik=" + nik);
                    }
                } else {
                    Toast.makeText(LoginActivity.this, "NIK tidak ditemukan!", Toast.LENGTH_SHORT).show();
                    Log.d(TAG, "NIK tidak ditemukan untuk input: " + nik);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(LoginActivity.this, "Gagal mengakses database: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                Log.e(TAG, "onCancelled: " + error.getMessage());
            }
        });
    }

    // Helper static inner class for safe parse (since Java tidak punya Long.parseLongSafe)
    private static class Long {
        static long parseLongSafe(String s) {
            try {
                return java.lang.Long.parseLong(s);
            } catch (Exception e) {
                return 0L;
            }
        }
    }
}