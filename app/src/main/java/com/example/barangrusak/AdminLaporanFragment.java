package com.example.barangrusak;

import android.os.Bundle;
import android.view.*;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.*;

import java.util.*;

public class AdminLaporanFragment extends Fragment {

    private RecyclerView rvLaporan;
    private AdminLaporanAdapter adapter;
    private final List<Laporan> listLaporan = new ArrayList<>();

    private DatabaseReference dbLaporan, dbBarang;

    @Override
    public View onCreateView(LayoutInflater inf, ViewGroup container, Bundle s) {
        View v = inf.inflate(R.layout.fragment_admin_laporan, container, false);

        rvLaporan = v.findViewById(R.id.rvLaporan);
        rvLaporan.setLayoutManager(new LinearLayoutManager(getContext()));

        dbLaporan = FirebaseDatabase.getInstance().getReference("laporan");
        dbBarang = FirebaseDatabase.getInstance().getReference("barang");

        adapter = new AdminLaporanAdapter(getContext(), listLaporan);
        rvLaporan.setAdapter(adapter);

        loadData();
        return v;
    }

    // load data laporan
    private void loadData() {
        dbLaporan.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snap) {
                listLaporan.clear();

                // ambil semua laporan
                for (DataSnapshot s : snap.getChildren()) {
                    Laporan l = s.getValue(Laporan.class);
                    if (l != null) {
                        l.setId(s.getKey());
                        listLaporan.add(l);
                    }
                }

                // sort: tanggal terbaru → fallback nama barang
                listLaporan.sort((a, b) -> {
                    try {
                        int c = b.getTanggal().compareTo(a.getTanggal());
                        if (c != 0) return c;
                    } catch (Exception ignore) {}

                    return Objects.toString(a.getNama_barang(), "")
                            .compareToIgnoreCase(Objects.toString(b.getNama_barang(), ""));
                });

                // ambil nama barang untuk tiap laporan
                ambilNamaBarang();
            }

            @Override public void onCancelled(@NonNull DatabaseError err) {}
        });
    }

    // ambil field nama_barang dari tabel barang
    private void ambilNamaBarang() {
        // jika tidak ada data, langsung refresh adapter
        if (listLaporan.isEmpty()) {
            adapter.notifyDataSetChanged();
            return;
        }

        // hitung selesai untuk load nama barang
        final int total = listLaporan.size();
        final int[] selesai = {0};

        for (Laporan l : listLaporan) {
            dbBarang.child(l.getId_barang())
                    .addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot snap) {
                            Barang b = snap.getValue(Barang.class);
                            if (b != null) {
                                l.setNama_barang(b.getNama());
                            }

                            selesai[0]++;
                            // update adapter hanya 1x ketika semua sudah selesai
                            if (selesai[0] == total) adapter.notifyDataSetChanged();
                        }

                        @Override public void onCancelled(@NonNull DatabaseError error) {
                            selesai[0]++;
                            if (selesai[0] == total) adapter.notifyDataSetChanged();
                        }
                    });
        }
    }
}