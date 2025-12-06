package com.example.barangrusak;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class BarangAdapter extends RecyclerView.Adapter<BarangAdapter.ViewHolder> {

    private Context context;
    private List<Barang> barangList;
    private List<String> barangKeys;

    // ThreadPool -> lebih aman dari Thread manual
    private final ExecutorService executor = Executors.newFixedThreadPool(4);

    public BarangAdapter(Context context, List<Barang> barangList, List<String> barangKeys) {
        this.context = context;
        this.barangList = barangList;
        this.barangKeys = barangKeys;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_barang, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {

        Barang barang = barangList.get(position);
        String idBarang = barangKeys.get(position);

        holder.tvNama.setText(barang.getNama());
        holder.tvLokasi.setText("Lokasi: " + barang.getLokasi());

        // =============================
        // CEK: SUDAH PUNYA URL? langsung Glide
        // =============================
        if (barang.getGambar_url() != null) {
            Glide.with(context)
                    .load(barang.getGambar_url())
                    .centerCrop()
                    .into(holder.imgBarang);
        } else {

            // =============================
            // FETCH PUBLIC URL dari API
            // =============================
            executor.execute(() -> {
                try {
                    String apiUrl = "https://iwansihite.pythonanywhere.com/public-url/" + barang.getPath_gambar();

                    URL url = new URL(apiUrl);
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("GET");

                    BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder response = new StringBuilder();

                    String line;
                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                    reader.close();

                    JSONObject json = new JSONObject(response.toString());

                    if (json.has("url")) {

                        String publicUrl = json.getString("url");

                        // Simpan biar tidak fetch ulang saat scroll
                        barang.setGambar_url(publicUrl);

                        // Update UI
                        holder.itemView.post(() ->
                                Glide.with(context)
                                        .load(publicUrl)
                                        .centerCrop()
                                        .into(holder.imgBarang)
                        );
                    }

                } catch (Exception e) {
                    e.printStackTrace();
                }
            });
        }

        // =============================
        // KLIK ITEM
        // =============================
        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, DetailBarangActivity.class);
            intent.putExtra("id_barang", idBarang);
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return barangList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgBarang;
        TextView tvNama, tvLokasi;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgBarang = itemView.findViewById(R.id.imgBarang);
            tvNama = itemView.findViewById(R.id.tvNamaBarang);
            tvLokasi = itemView.findViewById(R.id.tvLokasiBarang);
        }
    }
}