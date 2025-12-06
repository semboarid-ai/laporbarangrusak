package com.example.barangrusak;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.*;

public class RegisterActivity extends AppCompatActivity {

    EditText etNama, etNik, etEmail, etPassword;
    LinearLayout btnRegister;
    TextView tvLogin;
    DatabaseReference db = FirebaseDatabase.getInstance().getReference("users");
    private boolean isProcessing = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        etNama = findViewById(R.id.etNama);
        etNik = findViewById(R.id.etNik);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnRegister = findViewById(R.id.btnRegister);
        tvLogin = findViewById(R.id.tvLogin);

        btnRegister.setOnClickListener(v -> registerUser());

        tvLogin.setOnClickListener(v ->
                startActivity(new Intent(RegisterActivity.this, LoginActivity.class))
        );
    }

    private void registerUser() {

        if (isProcessing) return;
        isProcessing = true;
        btnRegister.setEnabled(false);

        String nama = etNama.getText().toString().trim();
        String nikStr = etNik.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (nama.isEmpty() || nikStr.isEmpty() || email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Semua field harus diisi", Toast.LENGTH_SHORT).show();
            isProcessing = false;
            btnRegister.setEnabled(true);
            return;
        }

        long nik;
        try {
            nik = Long.parseLong(nikStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "NIK harus berupa angka", Toast.LENGTH_SHORT).show();
            isProcessing = false;
            btnRegister.setEnabled(true);
            return;
        }

        cekNikDiFirebase(nama, nik, email, password);
    }

    private void cekNikDiFirebase(String nama, long nik, String email, String password) {
        db.orderByChild("nik").equalTo(nik)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot snapshot) {

                        if (!snapshot.exists()) {
                            Toast.makeText(RegisterActivity.this,
                                    "NIK belum didaftarkan oleh admin",
                                    Toast.LENGTH_LONG).show();
                            isProcessing = false;
                            btnRegister.setEnabled(true);
                            return;
                        }

                        DataSnapshot userSnap = snapshot.getChildren().iterator().next();
                        String userId = userSnap.getKey();

                        Boolean isReg = userSnap.child("isRegistered").getValue(Boolean.class);
                        if (isReg != null && isReg) {
                            Toast.makeText(RegisterActivity.this,
                                    "NIK sudah dipakai untuk registrasi",
                                    Toast.LENGTH_LONG).show();
                            isProcessing = false;
                            btnRegister.setEnabled(true);
                            return;
                        }

                        simpanKeFirebase(userId, nama, nik, email, password);
                    }

                    @Override
                    public void onCancelled(DatabaseError error) {
                        Toast.makeText(RegisterActivity.this,
                                "Firebase error: " + error.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void simpanKeFirebase(String userId, String nama, long nik, String email, String password) {

        UserModel user = new UserModel(
                email,
                nama,
                nik,
                password,
                "staff",
                true,
                ""
        );

        db.child(userId).setValue(user)
                .addOnSuccessListener(a -> {
                    isProcessing = false;
                    btnRegister.setEnabled(true);

                    Toast.makeText(this, "Registrasi berhasil", Toast.LENGTH_SHORT).show();
                    startActivity(new Intent(RegisterActivity.this, LoginActivity.class));
                    finish();
                })
                .addOnFailureListener(e -> {
                    isProcessing = false;
                    btnRegister.setEnabled(true);

                    Toast.makeText(this, "Gagal menyimpan data: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }
}