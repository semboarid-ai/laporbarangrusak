package com.example.barangrusak;

import android.content.Context;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.database.FirebaseDatabase;

import org.json.JSONObject;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class UsersAdapter extends RecyclerView.Adapter<UsersAdapter.ViewHolder> {

    private final Context ctx;
    private final ArrayList<User> list;
    private final ExecutorService executor = Executors.newFixedThreadPool(4);

    public interface OnEditClickListener { void onEdit(User user); }
    public interface OnChangePhotoListener { void onChangePhoto(User user); }
    public interface PublicUrlCallback { void onUrlReady(String url); }

    private final OnEditClickListener editListener;
    private final OnChangePhotoListener photoListener;

    public UsersAdapter(Context ctx, ArrayList<User> list,
                        OnEditClickListener editListener,
                        OnChangePhotoListener photoListener) {
        this.ctx = ctx;
        this.list = list;
        this.editListener = editListener;
        this.photoListener = photoListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(ctx).inflate(R.layout.item_user, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int pos) {
        User u = list.get(pos);

        h.tvNama.setText(u.getNama());
        h.tvEmail.setText(u.getEmail());
        h.tvNik.setText("NIK: " + u.getNik());
        h.tvRole.setText("Role: " + u.getRole());

        // load foto profil via supabase public url
        String pathFoto = u.getPath_foto();
        if (pathFoto != null && !pathFoto.isEmpty()) {
            fetchPublicUrl(pathFoto, url -> Glide.with(ctx)
                    .load(url)
                    .placeholder(R.color.gray_light)
                    .into(h.imgFoto));
        } else {
            h.imgFoto.setImageResource(R.color.gray_light);
        }

        h.btnEdit.setOnClickListener(v -> editListener.onEdit(u));
        h.btnHapus.setOnClickListener(v -> confirmDelete(u));
    }

    @Override
    public void onViewRecycled(@NonNull ViewHolder holder) {
        Glide.with(ctx).clear(holder.imgFoto);
        super.onViewRecycled(holder);
    }

    @Override
    public int getItemCount() { return list.size(); }

    private void confirmDelete(User u) {
        new android.app.AlertDialog.Builder(ctx)
                .setTitle("hapus user?")
                .setMessage("yakin ingin menghapus user?")
                .setPositiveButton("ya", (d, w) ->
                        FirebaseDatabase.getInstance()
                                .getReference("users")
                                .child(u.getId())
                                .removeValue())
                .setNegativeButton("batal", null)
                .show();
    }

    // fetch public url dari python server
    private void fetchPublicUrl(String pathFile, PublicUrlCallback callback) {
        executor.execute(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(
                        "https://iwansihite.pythonanywhere.com/public-url/" + pathFile
                ).openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);

                InputStream is = conn.getInputStream();
                StringBuilder sb = new StringBuilder();
                int ch;
                while ((ch = is.read()) != -1) sb.append((char) ch);
                is.close();

                JSONObject obj = new JSONObject(sb.toString());
                String publicUrl = obj.optString("url", null);

                if (publicUrl != null) {
                    ((android.app.Activity) ctx).runOnUiThread(() -> callback.onUrlReady(publicUrl));
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    // viewholder
    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgFoto;
        TextView tvNama, tvEmail, tvNik, tvRole;
        Button btnEdit, btnHapus;

        ViewHolder(@NonNull View v) {
            super(v);
            imgFoto = v.findViewById(R.id.imgFoto);
            tvNama = v.findViewById(R.id.tvNama);
            tvEmail = v.findViewById(R.id.tvEmail);
            tvNik = v.findViewById(R.id.tvNik);
            tvRole = v.findViewById(R.id.tvRole);
            btnEdit = v.findViewById(R.id.btnEdit);
            btnHapus = v.findViewById(R.id.btnHapus);
        }
    }
}