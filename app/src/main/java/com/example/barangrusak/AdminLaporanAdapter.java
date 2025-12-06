package com.example.barangrusak;

import android.app.AlertDialog;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.*;
import android.widget.*;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AdminLaporanAdapter extends RecyclerView.Adapter<AdminLaporanAdapter.ViewHolder> {

    private Context ctx;
    private List<Laporan> list;
    private DatabaseReference db = FirebaseDatabase.getInstance().getReference("laporan");

    // executor tunggal untuk semua request
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());

    public AdminLaporanAdapter(Context ctx, List<Laporan> list) {
        this.ctx = ctx;
        this.list = list;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int vt) {
        View v = LayoutInflater.from(ctx).inflate(R.layout.item_laporan_admin, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int pos) {
        Laporan l = list.get(pos);

        h.tvNamaBarang.setText(l.getNama_barang());
        h.tvDeskripsi.setText("Deskripsi: " + l.getDeskripsi());
        h.tvTanggal.setText("Tanggal: " + l.getTanggal());
        h.tvStatus.setText("Status: " + l.getStatus());
        h.tvTanggapan.setText("Tanggapan: " + l.getTanggapan_admin());

        // load foto: jika belum ada url, ambil dari backend python
        if (l.getFoto_url() == null && l.getPath_foto() != null) {
            ambilPublicUrlSupabase(l.getPath_foto(), url -> {
                if (url != null) l.setFoto_url(url);
                loadImage(h.imgFoto, url);
            });
        } else {
            loadImage(h.imgFoto, l.getFoto_url());
        }

        h.btnEdit.setOnClickListener(v -> editDialog(l));
        h.btnHapus.setOnClickListener(v -> hapusDialog(l));
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    // load gambar dengan glide
    private void loadImage(ImageView img, String url) {
        Glide.with(ctx)
                .load(url)
                .placeholder(R.color.gray_light)
                .into(img);
    }

    // ambil public url supabase via backend python
    private void ambilPublicUrlSupabase(String path, SupabaseCallback cb) {
        executor.execute(() -> {
            String result = null;

            try {
                URL url = new URL("https://iwansihite.pythonanywhere.com/public-url/" + path);
                HttpURLConnection c = (HttpURLConnection) url.openConnection();
                c.setRequestMethod("GET");

                BufferedReader br = new BufferedReader(new InputStreamReader(c.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);

                result = new JSONObject(sb.toString()).getString("url");

            } catch (Exception e) {
                e.printStackTrace();
            }

            String finalRes = result;
            handler.post(() -> cb.onResult(finalRes));
        });
    }

    interface SupabaseCallback {
        void onResult(String url);
    }

    // dialog edit laporan
    private void editDialog(Laporan l) {
        View view = LayoutInflater.from(ctx).inflate(R.layout.dialog_edit_laporan, null);

        EditText etTanggapan = view.findViewById(R.id.etTanggapan);
        Spinner spStatus = view.findViewById(R.id.spStatus);

        ArrayAdapter<String> ad = new ArrayAdapter<>(
                ctx,
                android.R.layout.simple_spinner_item,
                new String[]{"Menunggu", "Diproses", "Selesai"}
        );
        spStatus.setAdapter(ad);

        etTanggapan.setText(l.getTanggapan_admin());
        spStatus.setSelection(ad.getPosition(l.getStatus()));

        new AlertDialog.Builder(ctx)
                .setTitle("Update Laporan")
                .setView(view)
                .setPositiveButton("Simpan", (d, w) -> {
                    db.child(l.getId()).child("tanggapan_admin")
                            .setValue(etTanggapan.getText().toString());

                    db.child(l.getId()).child("status")
                            .setValue(spStatus.getSelectedItem().toString());
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    // dialog hapus
    private void hapusDialog(Laporan l) {
        new AlertDialog.Builder(ctx)
                .setTitle("Hapus Laporan?")
                .setMessage("Yakin ingin menghapus laporan ini?")
                .setPositiveButton("Hapus", (d, w) ->
                        db.child(l.getId()).removeValue()
                )
                .setNegativeButton("Batal", null)
                .show();
    }

    // viewholder
    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgFoto;
        TextView tvNamaBarang, tvDeskripsi, tvTanggal, tvStatus, tvTanggapan;
        Button btnEdit, btnHapus;

        ViewHolder(@NonNull View v) {
            super(v);
            imgFoto = v.findViewById(R.id.imgFoto);
            tvNamaBarang = v.findViewById(R.id.tvNamaBarang);
            tvDeskripsi = v.findViewById(R.id.tvDeskripsi);
            tvTanggal = v.findViewById(R.id.tvTanggal);
            tvStatus = v.findViewById(R.id.tvStatus);
            tvTanggapan = v.findViewById(R.id.tvTanggapan);
            btnEdit = v.findViewById(R.id.btnEdit);
            btnHapus = v.findViewById(R.id.btnHapus);
        }
    }
}