package com.example.tramquantrac.activities;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.example.tramquantrac.R;
import com.example.tramquantrac.fragments.ChartFragment;
import com.example.tramquantrac.fragments.HistoryFragment;
import com.example.tramquantrac.fragments.HomeFragment;
import com.example.tramquantrac.fragments.NotificationFragment;
import com.example.tramquantrac.fragments.SettingsFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);

        // Nút bấm nổi AI
        com.google.android.material.floatingactionbutton.FloatingActionButton fabAI = findViewById(R.id.fabAI);
        fabAI.setOnClickListener(v -> startActivity(new android.content.Intent(MainActivity.this, ChatAiActivity.class)));

        // 1. Khai báo sự kiện bấm Menu TRƯỚC để hệ thống sẵn sàng chuyển trang
        bottomNav.setOnItemSelectedListener(item -> {
            Fragment selectedFragment = null;
            int itemId = item.getItemId();

            if (itemId == R.id.nav_home) {
                selectedFragment = new HomeFragment();
            } else if (itemId == R.id.nav_chart) {
                selectedFragment = new ChartFragment();
            } else if (itemId == R.id.nav_history) {
                selectedFragment = new HistoryFragment();
            } else if (itemId == R.id.nav_notification) {
                selectedFragment = new NotificationFragment();
            } else if (itemId == R.id.nav_settings) {
                selectedFragment = new SettingsFragment();
            }

            // Tiến hành đổi màn hình con
            if (selectedFragment != null) {
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.fragment_container, selectedFragment)
                        .commit();
            }
            return true;
        });

        // 2. Logic kiểm tra và quyết định mở màn hình nào đầu tiên
        if (savedInstanceState == null) {
            // --- LOGIC XỬ LÝ KHI NGƯỜI DÙNG BẤM VÀO THÔNG BÁO TỪ FIREBASE ---
            if (getIntent() != null && getIntent().hasExtra("OPEN_FRAGMENT")) {
                String target = getIntent().getStringExtra("OPEN_FRAGMENT");
                if ("NOTIFICATION".equals(target)) {
                    // Tự động giả lập cú click vào tab Thông báo trên thanh Menu
                    bottomNav.setSelectedItemId(R.id.nav_notification);
                }
            } else {
                // --- LOGIC MẶC ĐỊNH: Mở bình thường thì vào thẳng tab Home ---
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.fragment_container, new HomeFragment())
                        .commit();
            }
        }
    }
}