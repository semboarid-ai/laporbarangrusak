package com.example.barangrusak;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HomeFragment extends Fragment {

    private LinearLayout btnCameraQR, btnListBarang;
    private RecyclerView recyclerLaporan;
    private DatabaseReference dbRef;
    private List<Laporan> laporanList;
    private LaporanAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        btnCameraQR = view.findViewById(R.id.btnCameraQR);
        btnListBarang = view.findViewById(R.id.btnListBarang);
        recyclerLaporan = view.findViewById(R.id.recyclerLaporan);

        btnCameraQR.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), CameraQrActivity.class);
            startActivity(intent);
        });

        btnListBarang.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), ListBarangActivity.class);
            startActivity(intent);
        });

        recyclerLaporan.setLayoutManager(new LinearLayoutManager(getContext()));
        laporanList = new ArrayList<>();

        // klik laporan → buka DetailLaporanActivity
        adapter = new LaporanAdapter(laporanList, laporan -> {
            Intent intent = new Intent(getActivity(), DetailLaporanActivity.class);
            intent.putExtra("id_laporan", laporan.getId());
            intent.putExtra("id_barang", laporan.getId_barang());
            startActivity(intent);
        });
        recyclerLaporan.setAdapter(adapter);

        dbRef = FirebaseDatabase.getInstance().getReference();
        loadLaporan();

        return view;
    }

    private void loadLaporan() {
        dbRef.child("laporan").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                laporanList.clear();

                for (DataSnapshot data : snapshot.getChildren()) {
                    Laporan laporan = data.getValue(Laporan.class);
                    if (laporan != null) {

                        // ambil key firebase sebagai ID laporan
                        laporan.setId(data.getKey());

                        laporanList.add(laporan);
                    }
                }

                // Ambil data barang untuk mendapatkan nama_barang
                dbRef.child("barang").addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot barangSnap) {

                        for (Laporan laporan : laporanList) {

                            DataSnapshot brgSnap = barangSnap.child(laporan.getId_barang());

                            if (brgSnap.exists()) {
                                String namaBarang = brgSnap.child("nama").getValue(String.class);
                                laporan.setNama_barang(namaBarang != null ? namaBarang : "-");
                            } else {
                                laporan.setNama_barang("-");
                            }
                        }

                        // Urutkan laporan dari tanggal terbaru ke lama
                        Collections.sort(laporanList, new Comparator<Laporan>() {

                            final SimpleDateFormat sdf =
                                    new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

                            @Override
                            public int compare(Laporan lap1, Laporan lap2) {
                                try {
                                    Date d1 = sdf.parse(lap1.getTanggal());
                                    Date d2 = sdf.parse(lap2.getTanggal());
                                    if (d1 == null || d2 == null) return 0;
                                    return d2.compareTo(d1);
                                } catch (Exception e) {
                                    return 0;
                                }
                            }
                        });

                        adapter.notifyDataSetChanged();
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }
}