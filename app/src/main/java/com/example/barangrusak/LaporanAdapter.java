package com.example.barangrusak;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import org.json.JSONObject;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class LaporanAdapter extends RecyclerView.Adapter<LaporanAdapter.ViewHolder> {

    private List<Laporan> laporanList;
    private OnItemClickListener listener;

    // url backend
    private final String BACKEND_URL = "https://iwansihite.pythonanywhere.com/public-url/";

    // cache supaya tidak request berulang
    private final HashMap<String, String> urlCache = new HashMap<>();

    // http client
    private final OkHttpClient client = new OkHttpClient();

    public interface OnItemClickListener {
        void onItemClick(Laporan laporan);
    }

    public LaporanAdapter(List<Laporan> laporanList, OnItemClickListener listener) {
        this.laporanList = laporanList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_laporan, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int pos) {
        Laporan l = laporanList.get(pos);

        h.tvNamaBarang.setText(l.getNama_barang() != null ? l.getNama_barang() : "-");
        h.tvDeskripsi.setText(l.getDeskripsi() != null ? l.getDeskripsi() : "(tidak ada deskripsi)");
        h.tvStatus.setText(l.getStatus() != null ? l.getStatus() : "Belum diproses");
        h.tvTanggal.setText(l.getTanggal() != null ? l.getTanggal() : "-");

        // load otomatis pakai backend
        loadImageFromBackend(l.getPath_foto(), h);

        h.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(l);
        });
    }

    @Override
    public int getItemCount() {
        return laporanList.size();
    }

    // ===========================
    // ambil url final via backend
    // ===========================
    private void loadImageFromBackend(String path, ViewHolder h) {

        // no image
        if (path == null || path.isEmpty()) {
            h.ivFoto.setImageResource(R.color.gray_light);
            return;
        }

        // cek cache
        if (urlCache.containsKey(path)) {
            loadGlide(h, urlCache.get(path));
            return;
        }

        // panggil backend
        String urlRequest = BACKEND_URL + path;

        Request req = new Request.Builder()
                .url(urlRequest)
                .get()
                .build();

        client.newCall(req).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                h.ivFoto.post(() -> h.ivFoto.setImageResource(R.color.purple_accent));
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response res) throws IOException {
                if (!res.isSuccessful()) {
                    h.ivFoto.post(() -> h.ivFoto.setImageResource(R.color.purple_accent));
                    return;
                }

                try {
                    String body = res.body().string();
                    JSONObject json = new JSONObject(body);
                    String finalUrl = json.optString("url", null);

                    if (finalUrl == null) {
                        h.ivFoto.post(() -> h.ivFoto.setImageResource(R.color.purple_accent));
                        return;
                    }

                    // simpan cache
                    urlCache.put(path, finalUrl);

                    // load gambar
                    h.ivFoto.post(() -> loadGlide(h, finalUrl));

                } catch (Exception e) {
                    h.ivFoto.post(() -> h.ivFoto.setImageResource(R.color.purple_accent));
                }
            }
        });
    }

    // load glide
    private void loadGlide(ViewHolder h, String url) {
        Glide.with(h.itemView.getContext())
                .load(url)
                .placeholder(R.color.green_primary)
                .error(R.color.purple_accent)
                .into(h.ivFoto);
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivFoto;
        TextView tvNamaBarang, tvDeskripsi, tvStatus, tvTanggal;

        public ViewHolder(@NonNull View v) {
            super(v);
            ivFoto = v.findViewById(R.id.ivFotoLaporan);
            tvNamaBarang = v.findViewById(R.id.tvNamaBarang);
            tvDeskripsi = v.findViewById(R.id.tvDeskripsi);
            tvStatus = v.findViewById(R.id.tvStatus);
            tvTanggal = v.findViewById(R.id.tvTanggal);
        }
    }
}