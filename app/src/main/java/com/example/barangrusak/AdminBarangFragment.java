package com.example.barangrusak;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.database.*;

import java.util.ArrayList;
import java.util.Collections;

public class AdminBarangFragment extends Fragment {

    private RecyclerView rvBarang;
    private FloatingActionButton btnTambahBarang;

    private DatabaseReference dbRef;
    private ArrayList<Barang> barangList = new ArrayList<>();
    private ArrayList<String> barangKeys = new ArrayList<>();

    private AdminBarangAdapter adapter;

    public AdminBarangFragment() {}

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_admin_barang, container, false);

        rvBarang = view.findViewById(R.id.rvBarang);
        btnTambahBarang = view.findViewById(R.id.btnTambahBarang);

        rvBarang.setLayoutManager(new LinearLayoutManager(getContext()));

        adapter = new AdminBarangAdapter(getContext(), barangList, barangKeys);
        rvBarang.setAdapter(adapter);

        dbRef = FirebaseDatabase.getInstance().getReference("barang");

        loadBarangData();

        btnTambahBarang.setOnClickListener(v -> {
            Intent intent = new Intent(getContext(), TambahBarangActivity.class);
            startActivity(intent);
        });

        return view;
    }

    private void loadBarangData() {
        dbRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {

                barangList.clear();
                barangKeys.clear();

                for (DataSnapshot data : snapshot.getChildren()) {
                    Barang barang = data.getValue(Barang.class);
                    if (barang != null) {
                        barang.setId(data.getKey());
                        barang.setGambar_url(null);
                        barangList.add(barang);
                        barangKeys.add(data.getKey());
                    }
                }
                Collections.sort(barangList, (a, b) -> a.getNama().compareToIgnoreCase(b.getNama()));
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(getContext(), "Gagal memuat data", Toast.LENGTH_SHORT).show();
            }
        });
    }
}