package com.example.barangrusak;

import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.*;

import java.util.ArrayList;
import java.util.List;

public class ListBarangActivity extends AppCompatActivity {

    private RecyclerView recyclerBarang;
    private ImageButton btnBack;
    private DatabaseReference dbRef;

    private List<Barang> barangList;
    private List<String> barangKeys;

    private BarangAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list_barang);

        recyclerBarang = findViewById(R.id.recyclerBarang);
        btnBack = findViewById(R.id.btnBack);

        recyclerBarang.setLayoutManager(new LinearLayoutManager(this));

        barangList = new ArrayList<>();
        barangKeys = new ArrayList<>();

        adapter = new BarangAdapter(this, barangList, barangKeys);
        recyclerBarang.setAdapter(adapter);

        dbRef = FirebaseDatabase.getInstance().getReference("barang");

        btnBack.setOnClickListener(v -> finish());

        loadBarang();
    }

    private void loadBarang() {
        dbRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {

                barangList.clear();
                barangKeys.clear();

                for (DataSnapshot data : snapshot.getChildren()) {

                    Barang barang = data.getValue(Barang.class);

                    if (barang != null) {

                        // Set ID barang dari key Firebase
                        barang.setId(data.getKey());

                        // gambar_url biarkan null -> biar adapter fetch sendiri
                        barang.setGambar_url(null);

                        barangList.add(barang);
                        barangKeys.add(data.getKey());
                    }
                }

                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(ListBarangActivity.this, "Gagal memuat data", Toast.LENGTH_SHORT).show();
            }
        });
    }
}