package com.example.barangrusak;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.google.firebase.database.*;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Scanner;

public class ProfilFragment extends Fragment {

    private TextView tvNama, tvNIK, tvPosisi, tvEmail;
    private Button btnEdit, btnLogout, btnEditFoto, btnHapusFoto;
    private ImageView imgProfile;

    private DatabaseReference userRef;
    private String uid, currentPhotoPath;
    private ActivityResultLauncher<Intent> galleryLauncher;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profil, container, false);

        tvNama = view.findViewById(R.id.tvNama);
        tvNIK = view.findViewById(R.id.tvNIK);
        tvPosisi = view.findViewById(R.id.tvPosisi);
        tvEmail = view.findViewById(R.id.tvEmail);
        imgProfile = view.findViewById(R.id.imgProfile);

        btnEdit = view.findViewById(R.id.btnEdit);
        btnLogout = view.findViewById(R.id.btnLogout);
        btnEditFoto = view.findViewById(R.id.btnEditFoto);
        btnHapusFoto = view.findViewById(R.id.btnHapusFoto);

        SharedPreferences prefs = requireActivity().getSharedPreferences("UserData", Context.MODE_PRIVATE);
        uid = prefs.getString("uid", null);
        if (uid == null) {
            startActivity(new Intent(getContext(), LoginActivity.class));
            requireActivity().finish();
        } else {
            userRef = FirebaseDatabase.getInstance().getReference("users").child(uid);
            loadUserData();
        }

        setupGalleryLauncher();

        btnEdit.setOnClickListener(v -> showEditDialog());
        btnLogout.setOnClickListener(v -> logoutUser());
        btnEditFoto.setOnClickListener(v -> pilihFoto());
        btnHapusFoto.setOnClickListener(v -> hapusFotoProfil());

        return view;
    }

    private void loadUserData() {
        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists()) return;

                String nama = snapshot.child("nama").getValue(String.class);
                Integer nik = snapshot.child("nik").getValue(Integer.class);
                String role = snapshot.child("role").getValue(String.class);
                String email = snapshot.child("email").getValue(String.class);
                currentPhotoPath = snapshot.child("path_foto").getValue(String.class);

                tvNama.setText(nama != null ? nama : "-");
                tvNIK.setText(nik != null ? String.valueOf(nik) : "-");
                tvPosisi.setText(role != null ? role : "-");
                tvEmail.setText(email != null ? email : "-");

                if (currentPhotoPath != null && !currentPhotoPath.isEmpty()) {
                    fetchPhotoUrl(currentPhotoPath);
                } else {
                    imgProfile.setImageResource(R.drawable.profil_icon);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(getContext(), "gagal memuat data", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // fetch public url dari Python endpoint
    private void fetchPhotoUrl(String path) {
        new Thread(() -> {
            try {
                URL url = new URL("https://iwansihite.pythonanywhere.com/public-url/" + path);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setDoInput(true);

                int code = conn.getResponseCode();
                if (code == 200) {
                    Scanner scanner = new Scanner(conn.getInputStream()).useDelimiter("\\A");
                    String response = scanner.hasNext() ? scanner.next() : "";
                    JSONObject obj = new JSONObject(response);
                    String photoUrl = obj.getString("url");

                    requireActivity().runOnUiThread(() -> {
                        Glide.with(getContext())
                                .load(photoUrl)
                                .placeholder(R.drawable.profil_icon)
                                .into(imgProfile);
                    });
                } else {
                    requireActivity().runOnUiThread(() ->
                            imgProfile.setImageResource(R.drawable.profil_icon)
                    );
                }

            } catch (Exception e) {
                requireActivity().runOnUiThread(() ->
                        imgProfile.setImageResource(R.drawable.profil_icon)
                );
            }
        }).start();
    }

    // kode gallery, upload, hapus foto, edit, logout tetap sama
    private void setupGalleryLauncher() {
        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        Uri imgUri = result.getData().getData();
                        if (imgUri != null) uploadFotoBaru(imgUri);
                    }
                }
        );
    }

    private void pilihFoto() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        galleryLauncher.launch(intent);
    }

    private byte[] convertStreamToBytes(InputStream is) throws Exception {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] data = new byte[4096];
        int nRead;
        while ((nRead = is.read(data)) != -1) buffer.write(data, 0, nRead);
        return buffer.toByteArray();
    }

    private void uploadFotoBaru(Uri imgUri) {
        try {
            InputStream inputStream = requireActivity().getContentResolver().openInputStream(imgUri);
            byte[] fileBytes = convertStreamToBytes(inputStream);
            String fileName = "profile_" + System.currentTimeMillis() + ".jpg";

            new Thread(() -> {
                try {
                    String boundary = "----WebKitFormBoundary" + System.currentTimeMillis();
                    String LINE_FEED = "\r\n";

                    URL url = new URL("https://iwansihite.pythonanywhere.com/update/users");
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setDoOutput(true);
                    conn.setRequestMethod("PUT");
                    conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);

                    java.io.DataOutputStream request = new java.io.DataOutputStream(conn.getOutputStream());

                    request.writeBytes("--" + boundary + LINE_FEED);
                    request.writeBytes("Content-Disposition: form-data; name=\"old_path\"" + LINE_FEED + LINE_FEED);
                    request.writeBytes(currentPhotoPath != null ? currentPhotoPath : "");
                    request.writeBytes(LINE_FEED);

                    request.writeBytes("--" + boundary + LINE_FEED);
                    request.writeBytes("Content-Disposition: form-data; name=\"file\"; filename=\"" + fileName + "\"" + LINE_FEED);
                    request.writeBytes("Content-Type: image/jpeg" + LINE_FEED + LINE_FEED);
                    request.write(fileBytes);
                    request.writeBytes(LINE_FEED);

                    request.writeBytes("--" + boundary + "--" + LINE_FEED);
                    request.flush();
                    request.close();

                    if (conn.getResponseCode() == 200) {
                        String json = new String(convertStreamToBytes(conn.getInputStream()));
                        requireActivity().runOnUiThread(() -> {
                            try {
                                JSONObject obj = new JSONObject(json);
                                currentPhotoPath = obj.getString("path_file");
                                userRef.child("path_foto").setValue(currentPhotoPath);
                                Glide.with(getContext()).load(obj.getString("url")).into(imgProfile);
                                Toast.makeText(getContext(), "foto diperbarui", Toast.LENGTH_SHORT).show();
                            } catch (Exception e) {
                                Toast.makeText(getContext(), "gagal parse response", Toast.LENGTH_SHORT).show();
                            }
                        });
                    } else {
                        requireActivity().runOnUiThread(() ->
                                Toast.makeText(getContext(), "upload gagal", Toast.LENGTH_SHORT).show()
                        );
                    }
                } catch (Exception e) {
                    requireActivity().runOnUiThread(() ->
                            Toast.makeText(getContext(), "error upload foto", Toast.LENGTH_SHORT).show()
                    );
                }
            }).start();

        } catch (Exception e) {
            Toast.makeText(getContext(), "gagal membuka gambar", Toast.LENGTH_SHORT).show();
        }
    }

    private void hapusFotoProfil() {
        if (currentPhotoPath == null || currentPhotoPath.isEmpty()) {
            Toast.makeText(getContext(), "tidak ada foto untuk dihapus", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(getContext())
                .setTitle("hapus foto")
                .setMessage("yakin ingin menghapus foto profil?")
                .setPositiveButton("ya", (dialog, which) -> new Thread(() -> {
                    try {
                        URL url = new URL("https://iwansihite.pythonanywhere.com/delete");
                        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                        conn.setRequestMethod("DELETE");
                        conn.setDoOutput(true);
                        conn.setRequestProperty("Content-Type", "application/json");

                        JSONObject body = new JSONObject();
                        body.put("path_file", currentPhotoPath);
                        conn.getOutputStream().write(body.toString().getBytes());

                        int code = conn.getResponseCode();
                        requireActivity().runOnUiThread(() -> {
                            if (code == 200) {
                                userRef.child("path_foto").setValue("");
                                currentPhotoPath = "";
                                imgProfile.setImageResource(R.drawable.profil_icon);
                                Toast.makeText(getContext(), "foto berhasil dihapus", Toast.LENGTH_SHORT).show();
                            } else {
                                Toast.makeText(getContext(), "gagal menghapus foto", Toast.LENGTH_SHORT).show();
                            }
                        });
                    } catch (Exception e) {
                        requireActivity().runOnUiThread(() ->
                                Toast.makeText(getContext(), "error hapus foto", Toast.LENGTH_SHORT).show()
                        );
                    }
                }).start())
                .setNegativeButton("batal", null)
                .show();
    }

    private void showEditDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_edit_profil, null);

        EditText etNama = dialogView.findViewById(R.id.etNamaEdit);
        EditText etEmail = dialogView.findViewById(R.id.etEmailEdit);
        EditText etPassword = dialogView.findViewById(R.id.etPasswordEdit);

        etNama.setText(tvNama.getText().toString());
        etEmail.setText(tvEmail.getText().toString());

        new AlertDialog.Builder(getContext())
                .setTitle("edit profil")
                .setView(dialogView)
                .setPositiveButton("simpan", (dialog, which) -> {
                    String namaBaru = etNama.getText().toString().trim();
                    String emailBaru = etEmail.getText().toString().trim();
                    String passwordBaru = etPassword.getText().toString().trim();

                    if (namaBaru.isEmpty() || emailBaru.isEmpty()) {
                        Toast.makeText(getContext(), "nama & email wajib diisi", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    userRef.child("nama").setValue(namaBaru);
                    userRef.child("email").setValue(emailBaru);
                    if (!passwordBaru.isEmpty()) userRef.child("password").setValue(passwordBaru);

                    Toast.makeText(getContext(), "profil diperbarui", Toast.LENGTH_SHORT).show();
                    loadUserData();
                })
                .setNegativeButton("batal", null)
                .show();
    }

    private void logoutUser() {
        new AlertDialog.Builder(getContext())
                .setTitle("konfirmasi logout")
                .setMessage("yakin ingin logout?")
                .setPositiveButton("ya", (dialog, which) -> {
                    SharedPreferences.Editor editor = requireActivity().getSharedPreferences("UserData", Context.MODE_PRIVATE).edit();
                    editor.clear();
                    editor.apply();

                    startActivity(new Intent(getContext(), LoginActivity.class));
                    requireActivity().finish();
                })
                .setNegativeButton("batal", null)
                .show();
    }
}