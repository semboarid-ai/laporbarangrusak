package com.example.barangrusak;

import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.content.Context;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.List;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class AdapterLaporanBarang extends RecyclerView.Adapter<AdapterLaporanBarang.ViewHolder> {

    private Context context;
    private List<Laporan> laporanList;
    private OkHttpClient httpClient;
    private Handler mainHandler;

    private static final String BASE_API = "https://iwansihite.pythonanywhere.com/public-url/";

    public AdapterLaporanBarang(Context context, List<Laporan> laporanList) {
        this.context = context;
        this.laporanList = laporanList;
        this.httpClient = new OkHttpClient();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context)
                .inflate(R.layout.item_laporan_barang, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Laporan lap = laporanList.get(position);

        holder.tvTanggal.setText(lap.getTanggal() != null ? lap.getTanggal() : "");
        holder.tvDeskripsi.setText(lap.getDeskripsi() != null ? lap.getDeskripsi() : "");
        holder.tvStatus.setText(lap.getStatus() != null ? lap.getStatus() : "");

        // Reset image
        holder.imgFoto.setImageDrawable(null);

        String pathFoto = lap.getPath_foto();
        if (pathFoto != null && !pathFoto.trim().isEmpty()) {
            String apiEndpoint = BASE_API + pathFoto;
            fetchPublicUrlAndLoadImage(apiEndpoint, holder);
        } else {
            holder.imgFoto.setImageResource(R.drawable.report_icon);
        }
    }

    @Override
    public int getItemCount() {
        return laporanList == null ? 0 : laporanList.size();
    }

    private void fetchPublicUrlAndLoadImage(String apiEndpoint, ViewHolder holder) {
        Request request = new Request.Builder()
                .url(apiEndpoint)
                .get()
                .build();

        // pemanggilan async
        httpClient.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                // gagal koneksi -> tampilkan placeholder
                mainHandler.post(() -> {
                    holder.imgFoto.setImageResource(R.drawable.report_icon);
                });
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                if (!response.isSuccessful()) {
                    mainHandler.post(() -> {
                        holder.imgFoto.setImageResource(R.drawable.report_icon);
                    });
                    response.close();
                    return;
                }

                String body = response.body() != null ? response.body().string() : "";
                response.close();

                String publicUrl = parsePublicUrlFromBody(body);

                if (publicUrl == null || publicUrl.trim().isEmpty()) {
                    // tidak dapat URL
                    mainHandler.post(() -> {
                        holder.imgFoto.setImageResource(R.drawable.report_icon);
                    });
                    return;
                }

                final String finalUrl = publicUrl;
                mainHandler.post(() -> {
                    Glide.with(context)
                            .load(finalUrl)
                            .into(holder.imgFoto);
                });
            }
        });
    }

    private String parsePublicUrlFromBody(String body) {
        if (body == null) return null;

        body = body.trim();

        if (body.startsWith("http://") || body.startsWith("https://")) {
            return body;
        }

        try {
            JSONObject o = new JSONObject(body);

            if (o.has("url")) {
                Object urlObj = o.get("url");
                if (urlObj instanceof JSONObject) {
                    JSONObject uo = (JSONObject) urlObj;
                    // cek beberapa key umum
                    String[] keys = new String[]{"publicURL", "publicUrl", "public_url", "url"};
                    for (String k : keys) {
                        String val = uo.optString(k, null);
                        if (val != null && !val.isEmpty()) return val;
                    }
                    return uo.toString();
                } else {
                    return o.optString("url", null);
                }
            }

            String[] otherKeys = new String[]{"public_url", "publicURL", "publicUrl", "link", "data"};
            for (String k : otherKeys) {
                if (o.has(k)) {
                    Object u = o.get(k);
                    if (u instanceof String) {
                        return (String) u;
                    } else if (u instanceof JSONObject) {
                        JSONObject uo = (JSONObject) u;
                        // coba beberapa kemungkinan
                        String val = uo.optString("publicURL", uo.optString("publicUrl", uo.optString("url", "")));
                        if (!val.isEmpty()) return val;
                    }
                }
            }

        } catch (JSONException e) {
            e.printStackTrace();
        }

        return null;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {

        TextView tvTanggal, tvDeskripsi, tvStatus;
        ImageView imgFoto;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTanggal = itemView.findViewById(R.id.tvTanggalLap);
            tvDeskripsi = itemView.findViewById(R.id.tvDeskripsiLap);
            tvStatus = itemView.findViewById(R.id.tvStatusLap);
            imgFoto = itemView.findViewById(R.id.imgFotoLap);
        }
    }
}