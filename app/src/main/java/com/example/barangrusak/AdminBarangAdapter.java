package com.example.barangrusak;

import android.content.Context;
import android.content.Intent;
import android.os.AsyncTask;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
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

public class AdminBarangAdapter extends RecyclerView.Adapter<AdminBarangAdapter.ViewHolder> {

    private Context context;
    private List<Barang> barangList;
    private List<String> barangKeys;

    public AdminBarangAdapter(Context context, List<Barang> barangList, List<String> barangKeys) {
        this.context = context;
        this.barangList = barangList;
        this.barangKeys = barangKeys;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context)
                .inflate(R.layout.item_barang, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {

        Barang barang = barangList.get(position);

        holder.tvNama.setText(barang.getNama());
        holder.tvLokasi.setText(barang.getLokasi());

        // Ambil gambar_url dari Supabase jika belum ada
        if (barang.getGambar_url() == null && barang.getPath_gambar() != null) {
            ambilPublicUrlSupabase(barang.getPath_gambar(), url -> {
                barang.setGambar_url(url);

                Glide.with(context)
                        .load(url)
                        .placeholder(R.color.gray_light)
                        .into(holder.imgBarang);
            });
        } else {
            Glide.with(context)
                    .load(barang.getGambar_url())
                    .placeholder(R.color.gray_light)
                    .into(holder.imgBarang);
        }

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, AdminDetailBarangActivity.class);
            intent.putExtra("id_barang", barang.getId());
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

    // ===============================
    // Helper GET public URL Supabase
    // ===============================
    private void ambilPublicUrlSupabase(String path, SupabaseCallback callback) {

        ExecutorService executor = Executors.newSingleThreadExecutor();
        Handler handler = new Handler(Looper.getMainLooper());

        executor.execute(() -> {
            String hasilUrl = null;

            try {
                URL url = new URL("https://iwansihite.pythonanywhere.com/public-url/" + path);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");

                BufferedReader br = new BufferedReader(
                        new InputStreamReader(conn.getInputStream())
                );

                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line);
                }

                JSONObject json = new JSONObject(sb.toString());
                hasilUrl = json.getString("url");

            } catch (Exception e) {
                e.printStackTrace();
            }

            String finalUrl = hasilUrl;

            // Kembali ke MAIN THREAD
            handler.post(() -> callback.onResult(finalUrl));
        });
    }

    interface SupabaseCallback {
        void onResult(String url);
    }
}