package com.example.barangrusak;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.database.*;

import java.util.ArrayList;

public class AdminUsersFragment extends Fragment {

    private RecyclerView rv;
    private UsersAdapter adapter;
    private final ArrayList<User> list = new ArrayList<>();
    private final DatabaseReference db = FirebaseDatabase.getInstance().getReference("users");
    private FloatingActionButton btnTambahUser;
    private ValueEventListener listenerUsers;

    private boolean isSaving = false;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_admin_users, container, false);

        rv = v.findViewById(R.id.rvUsers);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));

        adapter = new UsersAdapter(requireContext(), list, this::dialogEditUser, null);
        rv.setAdapter(adapter);

        btnTambahUser = v.findViewById(R.id.btnTambahUser);
        btnTambahUser.setOnClickListener(view -> dialogTambahAtauEdit(null));

        loadUsers();
        return v;
    }

    // load semua user dari Firebase
    private void loadUsers() {
        listenerUsers = db.addValueEventListener(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                list.clear();
                for (DataSnapshot d : snapshot.getChildren()) {
                    User u = d.getValue(User.class);
                    if (u != null) { u.setId(d.getKey()); list.add(u); }
                }
                adapter.notifyDataSetChanged();
            }

            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (listenerUsers != null) db.removeEventListener(listenerUsers);
    }

    // dialog tambah atau edit user
    private void dialogTambahAtauEdit(User user) {
        AlertDialog.Builder b = new AlertDialog.Builder(requireContext());

        if (user == null) {
            // MODE TAMBAH: inflate layout yang hanya punya etNik
            View v = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_tambah_user, null);
            b.setView(v);

            EditText etNik = v.findViewById(R.id.etNik);

            b.setPositiveButton("Tambah", null);
            b.setNegativeButton("Batal", null);

            AlertDialog dialog = b.create();
            dialog.setOnShowListener(d -> {
                Button btn = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
                btn.setOnClickListener(view -> {
                    if (isSaving) return;
                    isSaving = true;

                    Long nikValue;
                    try {
                        nikValue = Long.parseLong(etNik.getText().toString().trim());
                    } catch (Exception e) {
                        Toast.makeText(requireContext(), "NIK tidak valid", Toast.LENGTH_SHORT).show();
                        isSaving = false;
                        return;
                    }

                    String id = db.push().getKey();
                    if (id == null) { isSaving = false; return; }

                    // buat user dengan nilai default / kosong kecuali nik
                    User u = new User(
                            id,
                            "",
                            "",
                            nikValue,
                            "",
                            "users/default.jpg",
                            "staff",
                            false
                    );

                    db.child(id).setValue(u).addOnCompleteListener(task -> {
                        if (!isAdded()) { isSaving = false; return; }
                        Toast.makeText(requireContext(),
                                task.isSuccessful() ? "User ditambahkan!" : "Gagal menyimpan",
                                Toast.LENGTH_SHORT).show();
                        isSaving = false;
                        if (task.isSuccessful()) dialog.dismiss();
                    });
                });
            });

            dialog.show();
        } else {
            // MODE EDIT: inflate layout edit yang harus berisi semua field
            View v = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_edit_user, null);
            b.setView(v);

            EditText etNama = v.findViewById(R.id.etNama);
            EditText etEmail = v.findViewById(R.id.etEmail);
            EditText etNik = v.findViewById(R.id.etNik);
            EditText etPassword = v.findViewById(R.id.etPassword);
            Spinner spRole = v.findViewById(R.id.spRole);

            // isi field dengan data user (safe, views ada di layout edit)
            etNama.setText(user.getNama());
            etEmail.setText(user.getEmail());
            etNik.setText(String.valueOf(user.getNik()));
            if (etPassword != null) etPassword.setText(user.getPassword());

            ArrayList<String> roles = new ArrayList<>();
            roles.add("staff"); roles.add("admin");
            ArrayAdapter<String> adapterRole = new ArrayAdapter<>(requireContext(),
                    android.R.layout.simple_spinner_item, roles);
            adapterRole.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            if (spRole != null) spRole.setAdapter(adapterRole);
            if (spRole != null) spRole.setSelection(Math.max(roles.indexOf(user.getRole()), 0));

            b.setPositiveButton("Simpan", null);
            b.setNegativeButton("Batal", null);

            AlertDialog dialog = b.create();
            dialog.setOnShowListener(d -> {
                Button btn = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
                btn.setOnClickListener(view -> {
                    if (isSaving) return;
                    isSaving = true;

                    Long nikValue;
                    try { nikValue = Long.parseLong(etNik.getText().toString().trim()); }
                    catch (Exception e) { Toast.makeText(requireContext(), "NIK tidak valid", Toast.LENGTH_SHORT).show(); isSaving = false; return; }

                    String id = user.getId();
                    if (id == null) { isSaving = false; return; }

                    User u = new User(
                            id,
                            etNama.getText().toString().trim(),
                            etEmail.getText().toString().trim(),
                            nikValue,
                            etPassword != null ? etPassword.getText().toString().trim() : user.getPassword(),
                            user.getPath_foto() != null ? user.getPath_foto() : "users/default.jpg",
                            spRole != null ? spRole.getSelectedItem().toString() : user.getRole(),
                            user.isIsRegistered()
                    );

                    db.child(id).setValue(u).addOnCompleteListener(task -> {
                        if (!isAdded()) { isSaving = false; return; }
                        Toast.makeText(requireContext(),
                                task.isSuccessful() ? "Data user diperbarui!" : "Gagal menyimpan",
                                Toast.LENGTH_SHORT).show();
                        isSaving = false;
                        if (task.isSuccessful()) dialog.dismiss();
                    });
                });
            });

            dialog.show();
        }
    }

    // edit dipanggil dari adapter
    private void dialogEditUser(User user) {
        dialogTambahAtauEdit(user);
    }
}