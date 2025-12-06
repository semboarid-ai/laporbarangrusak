package com.example.barangrusak;

import android.Manifest;
import android.app.ProgressDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.widget.*;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.google.firebase.database.*;

import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public class EditBarangActivity extends AppCompatActivity {

    private ImageView imgPreview, btnBack;
    private EditText etNama, etLokasi, etKet, etKodeQR;
    private Button btnGantiFoto, btnHapusFoto, btnSimpan;

    private String idBarang;
    private Barang barangData;
    private DatabaseReference barangRef, rootRef;

    private static final int REQ_GALERI = 100;
    private static final int REQ_KAMERA = 200;

    private Uri fotoBaruUri = null;
    private boolean fotoDihapus = false;
    private final AtomicBoolean isSaving = new AtomicBoolean(false);
    private ProgressDialog currentPd = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_barang);

        idBarang = getIntent().getStringExtra("id_barang");
        bindViews();
        barangRef = FirebaseDatabase.getInstance().getReference("barang").child(idBarang);
        rootRef = FirebaseDatabase.getInstance().getReference("barang");

        loadDataBarang();

        btnGantiFoto.setOnClickListener(v -> pilihFotoDialog());
        btnHapusFoto.setOnClickListener(v -> hapusFoto());
        btnSimpan.setOnClickListener(v -> simpanBarang());
        btnBack.setOnClickListener(v -> finish());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (currentPd != null && currentPd.isShowing()) currentPd.dismiss();
    }

    private void bindViews() {
        imgPreview = findViewById(R.id.imgPreview);
        etNama = findViewById(R.id.etNama);
        etLokasi = findViewById(R.id.etLokasi);
        etKet = findViewById(R.id.etKeterangan);
        etKodeQR = findViewById(R.id.etKodeQR);
        btnGantiFoto = findViewById(R.id.btnGantiFoto);
        btnHapusFoto = findViewById(R.id.btnHapusFoto);
        btnSimpan = findViewById(R.id.btnSimpan);
        btnBack = findViewById(R.id.btnBack);
    }

    // Load barang dari Firebase
    private void loadDataBarang() {
        barangRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(DataSnapshot s) {
                barangData = s.getValue(Barang.class);
                if (barangData == null) return;

                etNama.setText(barangData.getNama());
                etLokasi.setText(barangData.getLokasi());
                etKet.setText(barangData.getKeterangan());
                etKodeQR.setText(barangData.getKode_qr());

                if (barangData.getPath_gambar() != null) {
                    ambilPublicUrl(barangData.getPath_gambar(), url ->
                            Glide.with(EditBarangActivity.this)
                                    .load(url)
                                    .placeholder(R.color.gray_light)
                                    .into(imgPreview)
                    );
                }
            }
            @Override public void onCancelled(DatabaseError error) {}
        });
    }

    // PILIH FOTO
    private void pilihFotoDialog() {
        new android.app.AlertDialog.Builder(this)
                .setTitle("Ganti Foto")
                .setItems(new String[]{"Kamera","Galeri"}, (d,i) -> {
                    if (i==0) bukaKamera(); else bukaGaleri();
                }).show();
    }

    private void bukaGaleri() {
        startActivityForResult(new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI), REQ_GALERI);
    }

    private void bukaKamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, 123);
            return;
        }
        startActivityForResult(new Intent(MediaStore.ACTION_IMAGE_CAPTURE), REQ_KAMERA);
    }

    @Override
    protected void onActivityResult(int req, int res, @Nullable Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK) return;

        if (req == REQ_GALERI && data != null) {
            fotoBaruUri = data.getData();
            imgPreview.setImageURI(fotoBaruUri);
            fotoDihapus = false;
        } else if (req == REQ_KAMERA && data != null) {
            Bitmap bmp = (Bitmap) data.getExtras().get("data");
            try { fotoBaruUri = getImageUri(bmp); } catch (IOException e){ e.printStackTrace(); }
            if (fotoBaruUri != null) { imgPreview.setImageBitmap(bmp); fotoDihapus=false; }
        }
    }

    // Convert bitmap ke Uri
    private Uri getImageUri(Bitmap bmp) throws IOException {
        File temp = new File(getCacheDir(),"camera_"+System.currentTimeMillis()+".jpg");
        try (FileOutputStream fos = new FileOutputStream(temp)) { bmp.compress(Bitmap.CompressFormat.JPEG, 90, fos); }
        return Uri.fromFile(temp);
    }

    // HAPUS FOTO
    private void hapusFoto() {
        fotoDihapus=true;
        fotoBaruUri=null;
        imgPreview.setImageResource(R.drawable.placeholder_image_background);
    }

    // SIMPAN BARANG
    private void simpanBarang() {
        if (isSaving.get()) return;

        String nama = etNama.getText().toString().trim();
        String lokasi = etLokasi.getText().toString().trim();
        String ket = etKet.getText().toString().trim();
        String kodeQR = etKodeQR.getText().toString().trim();

        if (nama.isEmpty() || lokasi.isEmpty() || kodeQR.isEmpty()) {
            Toast.makeText(this,"Semua field wajib diisi!",Toast.LENGTH_SHORT).show();
            return;
        }

        cekKodeQRUnik(kodeQR, isValid -> {
            if (!isValid) {
                Toast.makeText(this,"Kode QR sudah digunakan barang lain!",Toast.LENGTH_LONG).show();
                return;
            }
            prosesSimpan(nama,lokasi,ket,kodeQR);
        });
    }

    private void cekKodeQRUnik(String kodeBaru, FirebaseCallback cb) {
        rootRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(DataSnapshot s) {
                for (DataSnapshot item : s.getChildren()) {
                    Barang b = item.getValue(Barang.class);
                    if (b==null) continue;
                    if (!item.getKey().equals(idBarang) && kodeBaru.equals(b.getKode_qr())) { cb.result(false); return; }
                }
                cb.result(true);
            }
            @Override public void onCancelled(DatabaseError error){ cb.result(false); }
        });
    }

    private void prosesSimpan(String nama,String lokasi,String ket,String kodeQR){
        if (!isSaving.compareAndSet(false,true)) return;
        runOnUiThread(() -> { btnSimpan.setEnabled(false); currentPd=ProgressDialog.show(this,"","Menyimpan..."); });

        if (fotoDihapus && barangData != null && barangData.getPath_gambar()!=null) hapusFileSupabase(barangData.getPath_gambar());

        if (fotoBaruUri != null) uploadFotoBaru(currentPd,nama,lokasi,ket,kodeQR);
        else updateDataFirebase(currentPd,nama,lokasi,ket,kodeQR, barangData==null?null:barangData.getPath_gambar());
    }

    private void uploadFotoBaru(ProgressDialog pd,String nama,String lokasi,String ket,String kodeQR){
        new Thread(() -> {
            try {
                File file = getFileFromUri(fotoBaruUri);
                String boundary = "----FormBoundary"+System.currentTimeMillis();
                URL url = new URL("https://iwansihite.pythonanywhere.com/update/barang");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("PUT");
                conn.setRequestProperty("Content-Type","multipart/form-data; boundary="+boundary);
                conn.setDoOutput(true);
                conn.setConnectTimeout(30000);
                conn.setReadTimeout(30000);

                try (DataOutputStream ds=new DataOutputStream(conn.getOutputStream());
                     FileInputStream fis = new FileInputStream(file)) {

                    // old_path
                    String oldPath = barangData==null||barangData.getPath_gambar()==null?"":barangData.getPath_gambar();
                    ds.writeBytes("--"+boundary+"\r\nContent-Disposition: form-data; name=\"old_path\"\r\n\r\n"+oldPath+"\r\n");

                    // file
                    ds.writeBytes("--"+boundary+"\r\nContent-Disposition: form-data; name=\"file\"; filename=\""+file.getName()+"\"\r\nContent-Type: image/jpeg\r\n\r\n");
                    byte[] buf = new byte[4096]; int len;
                    while((len=fis.read(buf))!=-1) ds.write(buf,0,len);
                    ds.writeBytes("\r\n--"+boundary+"--\r\n");
                }

                int code = conn.getResponseCode();
                InputStream is = code>=200&&code<400?conn.getInputStream():conn.getErrorStream();
                BufferedReader br = new BufferedReader(new InputStreamReader(is));
                StringBuilder sb = new StringBuilder(); String line;
                while((line=br.readLine())!=null) sb.append(line);
                br.close(); conn.disconnect();

                if(code<200||code>=400) throw new IOException("Server returned "+code+": "+sb);

                String newPath = new JSONObject(sb.toString()).getString("path_file");
                runOnUiThread(() -> updateDataFirebase(pd,nama,lokasi,ket,kodeQR,newPath));

            } catch(Exception e){
                e.printStackTrace();
                runOnUiThread(() -> {
                    if(pd!=null && pd.isShowing()) pd.dismiss();
                    Toast.makeText(this,"Gagal upload foto baru",Toast.LENGTH_LONG).show();
                    isSaving.set(false); btnSimpan.setEnabled(true);
                });
            }
        }).start();
    }

    private void updateDataFirebase(ProgressDialog pd,String nama,String lokasi,String ket,String kodeQR,String pathGambar){
        HashMap<String,Object> map = new HashMap<>();
        map.put("nama",nama); map.put("lokasi",lokasi); map.put("keterangan",ket);
        map.put("kode_qr",kodeQR); map.put("path_gambar",pathGambar);

        barangRef.updateChildren(map)
                .addOnSuccessListener(v -> { if(pd!=null&&pd.isShowing()) pd.dismiss();
                    Toast.makeText(this,"Barang berhasil diperbarui",Toast.LENGTH_LONG).show();
                    isSaving.set(false); btnSimpan.setEnabled(true); finish(); })
                .addOnFailureListener(e -> { if(pd!=null&&pd.isShowing()) pd.dismiss();
                    Toast.makeText(this,"Gagal menyimpan data: "+e.getMessage(),Toast.LENGTH_LONG).show();
                    isSaving.set(false); btnSimpan.setEnabled(true); });
    }

    // API Supabase
    private void hapusFileSupabase(String path){
        if(path==null||path.isEmpty()) return;
        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL("https://iwansihite.pythonanywhere.com/delete");
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("DELETE");
                conn.setRequestProperty("Content-Type","application/json");
                conn.setDoOutput(true);
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);

                JSONObject obj = new JSONObject(); obj.put("path_file",path);
                try(OutputStream os=conn.getOutputStream()){ os.write(obj.toString().getBytes()); os.flush(); }

                int code = conn.getResponseCode();
                InputStream is = code>=200&&code<400?conn.getInputStream():conn.getErrorStream();
                if(is!=null){ BufferedReader br=new BufferedReader(new InputStreamReader(is)); while(br.readLine()!=null); br.close(); }
            } catch(Exception ignored) {} finally { if(conn!=null) conn.disconnect(); }
        }).start();
    }

    private void ambilPublicUrl(String path,SupabaseCallback cb){
        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL("https://iwansihite.pythonanywhere.com/public-url/"+path);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(15000); conn.setReadTimeout(15000);

                BufferedReader br=new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb=new StringBuilder(); String L;
                while((L=br.readLine())!=null) sb.append(L); br.close();

                String finalStr = sb.toString();
                runOnUiThread(() -> {
                    try { cb.onResult(new JSONObject(finalStr).getString("url")); }
                    catch(Exception e){ e.printStackTrace(); }
                });
            } catch(Exception e){ e.printStackTrace(); }
            finally{ if(conn!=null) conn.disconnect(); }
        }).start();
    }

    // UTILS
    private File getFileFromUri(Uri uri) throws IOException {
        InputStream is = getContentResolver().openInputStream(uri);
        String fileName = getFileNameFromUri(uri);
        File tmp = new File(getCacheDir(), fileName);
        if(!tmp.exists()) tmp.createNewFile();
        try(OutputStream os=new FileOutputStream(tmp)){
            byte[] buf=new byte[1024]; int r;
            while((r=is.read(buf))!=-1) os.write(buf,0,r);
        }
        if(is!=null) is.close();
        return tmp;
    }

    private String getFileNameFromUri(Uri uri){
        String res=null;
        if("content".equals(uri.getScheme())){
            try(Cursor cursor=getContentResolver().query(uri,null,null,null,null)){
                if(cursor!=null&&cursor.moveToFirst()){
                    int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if(idx>=0) res=cursor.getString(idx);
                }
            }catch(Exception ignored){}
        }
        if(res==null) res=uri.getLastPathSegment();
        return res;
    }

    interface FirebaseCallback { void result(boolean ok); }
    interface SupabaseCallback { void onResult(String url); }
}