package com.example.tramquantrac.activities;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.tramquantrac.R;
import com.google.firebase.auth.FirebaseAuth;

public class ForgotPasswordActivity extends AppCompatActivity {

    private EditText edtEmailReset;
    private Button btnResetPassword;
    private TextView tvBackToLoginFromReset;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        mAuth = FirebaseAuth.getInstance();

        edtEmailReset = findViewById(R.id.edtEmailReset);
        btnResetPassword = findViewById(R.id.btnResetPassword);
        tvBackToLoginFromReset = findViewById(R.id.tvBackToLoginFromReset);

        tvBackToLoginFromReset.setOnClickListener(v -> finish()); // Đóng trang này để về Login

        btnResetPassword.setOnClickListener(v -> {
            String email = edtEmailReset.getText().toString().trim();
            if (email.isEmpty()) {
                Toast.makeText(ForgotPasswordActivity.this, "Vui lòng nhập Email!", Toast.LENGTH_SHORT).show();
                return;
            }

            // Gọi API Firebase gửi email reset
            mAuth.sendPasswordResetEmail(email)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Toast.makeText(ForgotPasswordActivity.this, "Đã gửi email đặt lại mật khẩu. Vui lòng kiểm tra hộp thư!", Toast.LENGTH_LONG).show();
                            finish();
                        } else {
                            Toast.makeText(ForgotPasswordActivity.this, "Lỗi: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                        }
                    });
        });
    }
}