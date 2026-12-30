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

public class RegisterActivity extends AppCompatActivity {

    TextInputLayout tilName, tilEmail, tilPassword, tilConfirm;
    TextInputEditText etName, etEmail, etPassword, etConfirm;
    Button btnRegister;
    TextView tvLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        tilName = findViewById(R.id.tilName);
        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        tilConfirm = findViewById(R.id.tilConfirm);
        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etConfirm = findViewById(R.id.etConfirm);
        btnRegister = findViewById(R.id.btnRegister);
        tvLogin = findViewById(R.id.tvLogin);

        btnRegister.setOnClickListener(v -> doRegister());
        tvLogin.setOnClickListener(v -> finish());
    }

    private String checkPassword(String pass) {
        if (pass.length() < 8 || pass.length() > 12) {
            return "Password must be 8 to 12 characters";
        }
        if (!pass.matches(".*[A-Z].*")) {
            return "Add at least one uppercase letter";
        }
        if (!pass.matches(".*[a-z].*")) {
            return "Add at least one lowercase letter";
        }
        if (!pass.matches(".*[0-9].*")) {
            return "Add at least one number";
        }
        if (!pass.matches(".*[^A-Za-z0-9].*")) {
            return "Add at least one special character (@, #, $, !)";
        }
        return null;
    }

    private void doRegister() {
        String name = etName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String pass = etPassword.getText().toString();
        String confirm = etConfirm.getText().toString();

        tilName.setError(null);
        tilEmail.setError(null);
        tilPassword.setError(null);
        tilConfirm.setError(null);

        if (name.isEmpty()) {
            tilName.setError("Enter your name");
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError("Enter a valid email");
            return;
        }

        String passError = checkPassword(pass);
        if (passError != null) {
            tilPassword.setError(passError);
            return;
        }

        if (!pass.equals(confirm)) {
            tilConfirm.setError("Passwords do not match");
            return;
        }

        SharedPreferences sp = getSharedPreferences("mdpa_prefs", MODE_PRIVATE);
        sp.edit()
                .putString("name", name)
                .putString("email", email)
                .putString("password", pass)
                .apply();

        Toast.makeText(this, "Account created, please login", Toast.LENGTH_SHORT).show();
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}