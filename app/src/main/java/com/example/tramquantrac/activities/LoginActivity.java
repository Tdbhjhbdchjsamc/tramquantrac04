package com.example.tramquantrac.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import com.example.tramquantrac.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.concurrent.Executor;

public class LoginActivity extends AppCompatActivity {

    private EditText edtEmail, edtPassword;
    private Button btnLogin;
    private ImageButton btnFaceID;
    private TextView tvRegister, tvForgotPassword;

    private FirebaseAuth mAuth;
    private DatabaseReference usersRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 1. Khởi tạo Firebase ĐẦU TIÊN
        mAuth = FirebaseAuth.getInstance();
        usersRef = FirebaseDatabase.getInstance().getReference("Users");

        // ================================================================
        // TÍNH NĂNG TỰ ĐỘNG ĐĂNG NHẬP (AUTO-LOGIN) VỚI FIREBASE
        // ================================================================
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            // Nếu Firebase nhớ là đã đăng nhập -> Bỏ qua màn hình Login, kiểm tra quyền và vào thẳng App
            checkUserRoleAndNavigate(currentUser.getUid());
            return; // Lệnh return này rất quan trọng: Giúp dừng vẽ giao diện Login
        }
        // ================================================================

        // Nếu chưa đăng nhập thì mới load giao diện Login lên
        setContentView(R.layout.activity_login);

        // 2. Ánh xạ View từ XML
        edtEmail = findViewById(R.id.edtEmail);
        edtPassword = findViewById(R.id.edtPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnFaceID = findViewById(R.id.btnFaceID);
        tvRegister = findViewById(R.id.tvRegister);
        tvForgotPassword = findViewById(R.id.tvForgotPassword);

        // 3. Bắt sự kiện click
        btnLogin.setOnClickListener(v -> loginWithEmailAndPassword());
        btnFaceID.setOnClickListener(v -> authenticateWithBiometrics());

        // Chuyển sang trang Đăng ký
        tvRegister.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, RegisterActivity.class));
        });

        // Chuyển sang trang Quên mật khẩu
        tvForgotPassword.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, ForgotPasswordActivity.class));
        });
    }

    // --- LOGIC ĐĂNG NHẬP VÀ PHÂN QUYỀN ---

    private void loginWithEmailAndPassword() {
        String email = edtEmail.getText().toString().trim();
        String password = edtPassword.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập Email và Mật khẩu!", Toast.LENGTH_SHORT).show();
            return;
        }

        // Bước 1: Gọi Firebase Auth để kiểm tra tài khoản
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            // Bước 2: Xác thực thành công -> Đi kiểm tra Role
                            checkUserRoleAndNavigate(user.getUid());
                        }
                    } else {
                        Toast.makeText(LoginActivity.this, "Sai tài khoản hoặc mật khẩu!", Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void checkUserRoleAndNavigate(String uid) {
        // Trỏ vào nhánh Users -> uid của người dùng hiện tại
        usersRef.child(uid).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String role = "member"; // Mặc định là khách hàng nếu không tìm thấy role

                if (snapshot.exists() && snapshot.child("role").getValue() != null) {
                    role = snapshot.child("role").getValue(String.class);
                }

                // Bước 3: Lưu quyền (role) vào bộ nhớ cục bộ (SharedPreferences) để dùng xuyên suốt App
                SharedPreferences prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
                prefs.edit().putString("USER_ROLE", role).apply();

                Toast.makeText(LoginActivity.this, "Đăng nhập với quyền: " + role.toUpperCase(), Toast.LENGTH_SHORT).show();

                // Bước 4: Chuyển hướng vào màn hình chính
                startActivity(new Intent(LoginActivity.this, MainActivity.class));
                finish(); // Đóng LoginActivity
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(LoginActivity.this, "Lỗi phân quyền: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    // --- LOGIC NHẬN DIỆN KHUÔN MẶT / VÂN TAY ---

    private void authenticateWithBiometrics() {
        FirebaseUser currentUser = mAuth.getCurrentUser();

        // Face ID chỉ hoạt động nếu người dùng đã từng đăng nhập trước đó (đã có phiên lưu trữ)
        if (currentUser == null) {
            Toast.makeText(this, "Vui lòng đăng nhập bằng mật khẩu lần đầu tiên!", Toast.LENGTH_LONG).show();
            return;
        }

        Executor executor = ContextCompat.getMainExecutor(this);
        BiometricPrompt biometricPrompt = new BiometricPrompt(LoginActivity.this,
                executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
                Toast.makeText(getApplicationContext(), "Lỗi Sinh trắc học: " + errString, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                // Face ID khớp -> Chuyển thẳng vào kiểm tra quyền và vào App
                checkUserRoleAndNavigate(currentUser.getUid());
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
                Toast.makeText(getApplicationContext(), "Khuôn mặt/Vân tay không khớp!", Toast.LENGTH_SHORT).show();
            }
        });

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Đăng nhập bảo mật")
                .setSubtitle("Sử dụng khuôn mặt hoặc vân tay của bạn")
                .setNegativeButtonText("Sử dụng mật khẩu")
                .build();

        biometricPrompt.authenticate(promptInfo);
    }
}