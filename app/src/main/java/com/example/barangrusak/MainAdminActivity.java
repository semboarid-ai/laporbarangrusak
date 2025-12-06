package com.example.barangrusak;

import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainAdminActivity extends AppCompatActivity {

    private BottomNavigationView bottomNavigationAdmin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main_admin);

        bottomNavigationAdmin = findViewById(R.id.bottom_navigation_admin);

        // Tampilkan fragment default (Home)
        if (savedInstanceState == null) {
            loadFragment(new AdminLaporanFragment());
        }

        bottomNavigationAdmin.setOnItemSelectedListener(item -> {
            Fragment selectedFragment = null;
            int itemId = item.getItemId();

            if (itemId == R.id.nav_kelola_laporan) {
                selectedFragment = new AdminLaporanFragment();
            } else if (itemId == R.id.nav_kelola_barang) {
                selectedFragment = new AdminBarangFragment();
            } else if (itemId == R.id.nav_kelola_user) {
                selectedFragment = new AdminUsersFragment();
            } else if (itemId == R.id.nav_admin_profil) {
                selectedFragment = new ProfilFragment();
            }

            if (selectedFragment != null) {
                loadFragment(selectedFragment);
                return true;
            } else {
                return false;
            }
        });
    }

    private void loadFragment(@NonNull Fragment fragment) {
        FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
        transaction.replace(R.id.admin_container, fragment);
        transaction.commit();
    }
}