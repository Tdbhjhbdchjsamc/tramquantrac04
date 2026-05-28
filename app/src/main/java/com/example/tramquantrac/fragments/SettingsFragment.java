package com.example.tramquantrac.fragments;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;

import com.example.tramquantrac.R;
import com.example.tramquantrac.activities.LoginActivity;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.firebase.auth.FirebaseAuth;

import java.util.Locale;

public class SettingsFragment extends Fragment {

    private SwitchMaterial switchDarkMode, switchLanguage;
    private Button btnEditProfile, btnLogout;
    private SharedPreferences prefs;

    public SettingsFragment() {
        // Fragment yêu cầu constructor rỗng
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_settings, container, false);

        // Ánh xạ các nút và công tắc
        switchDarkMode = view.findViewById(R.id.switchDarkMode);
        switchLanguage = view.findViewById(R.id.switchLanguage);
        btnEditProfile = view.findViewById(R.id.btnEditProfile);
        btnLogout = view.findViewById(R.id.btnLogout);

        // Mở bộ nhớ cục bộ (SharedPreferences) để lưu cài đặt
        prefs = requireActivity().getSharedPreferences("AppConfig", Context.MODE_PRIVATE);

        // --- 1. XỬ LÝ CHẾ ĐỘ TỐI (DARK MODE) ---
        boolean isDark = prefs.getBoolean("DARK_MODE", false);
        switchDarkMode.setChecked(isDark);

        switchDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean("DARK_MODE", isChecked).apply(); // Lưu lại vào máy
            if (isChecked) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
            }
        });

        // --- 2. XỬ LÝ NGÔN NGỮ ---
        boolean isEnglish = prefs.getBoolean("IS_ENGLISH", false);
        switchLanguage.setChecked(isEnglish);

        switchLanguage.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean("IS_ENGLISH", isChecked).apply();
            setAppLocale(isChecked ? "en" : "vi"); // Truyền mã ngôn ngữ
            requireActivity().recreate(); // Chạy lại màn hình để đổi ngôn ngữ tức thì
        });

        // --- 3. CHỈNH SỬA THÔNG TIN ---
        btnEditProfile.setOnClickListener(v -> {
            // Sẽ viết màn hình EditProfileActivity sau
            Toast.makeText(getContext(), "Tính năng chỉnh sửa thông tin đang phát triển", Toast.LENGTH_SHORT).show();
        });

        // --- 4. ĐĂNG XUẤT ---

        btnLogout.setOnClickListener(v -> {
            // 1. Xóa phiên làm việc tự động của Firebase
            FirebaseAuth.getInstance().signOut();

            // 2. Xóa luôn phân quyền User Role đã lưu ở máy (nếu có)
            requireActivity().getSharedPreferences("AppPrefs", Context.MODE_PRIVATE)
                    .edit()
                    .clear()
                    .apply();

            // 3. Đá người dùng về trang Đăng nhập và XÓA SẠCH lịch sử đa nhiệm của App
            Intent intent = new Intent(getActivity(), LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });

        return view;
    }

    // Hàm thay đổi ngôn ngữ hệ thống
    private void setAppLocale(String languageCode) {
        Locale locale = new Locale(languageCode);
        Locale.setDefault(locale);
        Configuration config = new Configuration();
        config.setLocale(locale);
        requireContext().getResources().updateConfiguration(config, requireContext().getResources().getDisplayMetrics());
    }
}