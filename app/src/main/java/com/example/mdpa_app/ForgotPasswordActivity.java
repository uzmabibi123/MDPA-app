package com.example.mdpa_app;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class ForgotPasswordActivity extends AppCompatActivity {

    TextInputLayout tilEmail;
    TextInputEditText etEmail;
    Button btnSend;
    TextView tvBack;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        tilEmail = findViewById(R.id.tilEmail);
        etEmail = findViewById(R.id.etEmail);
        btnSend = findViewById(R.id.btnSend);
        tvBack = findViewById(R.id.tvBack);

        btnSend.setOnClickListener(v -> sendLink());
        tvBack.setOnClickListener(v -> finish());
    }

    private void sendLink() {
        String email = etEmail.getText().toString().trim();
        tilEmail.setError(null);

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError("Enter a valid email");
            return;
        }

        SharedPreferences sp = getSharedPreferences("mdpa_prefs", MODE_PRIVATE);
        String savedEmail = sp.getString("email", null);

        if (savedEmail == null || !email.equalsIgnoreCase(savedEmail)) {
            tilEmail.setError("No account found with this email");
            return;
        }

        Toast.makeText(this, "Reset link sent to " + email, Toast.LENGTH_SHORT).show();
        startActivity(new Intent(this, ResetPasswordActivity.class));
    }
}