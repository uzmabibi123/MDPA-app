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

public class LoginActivity extends AppCompatActivity {

    TextInputLayout tilEmail, tilPassword;
    TextInputEditText etEmail, etPassword;
    Button btnLogin;
    TextView tvForgot, tvRegister;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvForgot = findViewById(R.id.tvForgot);
        tvRegister = findViewById(R.id.tvRegister);

        btnLogin.setOnClickListener(v -> doLogin());

        tvForgot.setOnClickListener(v ->
                startActivity(new Intent(LoginActivity.this, ForgotPasswordActivity.class)));

        tvRegister.setOnClickListener(v ->
                startActivity(new Intent(LoginActivity.this, RegisterActivity.class)));
    }

    private void doLogin() {
        String email = etEmail.getText().toString().trim();
        String pass = etPassword.getText().toString();

        tilEmail.setError(null);
        tilPassword.setError(null);

        if (email.isEmpty()) {
            tilEmail.setError("Enter your email");
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError("Email is not valid");
            return;
        }
        if (pass.isEmpty()) {
            tilPassword.setError("Enter your password");
            return;
        }

        SharedPreferences sp = getSharedPreferences("mdpa_prefs", MODE_PRIVATE);
        String savedEmail = sp.getString("email", null);
        String savedPass = sp.getString("password", null);
        String savedName = sp.getString("name", "");

        if (savedEmail == null || savedPass == null) {
            Toast.makeText(this, "No account found, please register first", Toast.LENGTH_SHORT).show();
            return;
        }

        if (email.equalsIgnoreCase(savedEmail) && pass.equals(savedPass)) {
            sp.edit()
                    .putString("logged_name", savedName)
                    .putString("logged_email", savedEmail)
                    .apply();
            startActivity(new Intent(this, DashboardActivity.class));
            finish();
        } else {
            Toast.makeText(this, "Wrong email or password", Toast.LENGTH_SHORT).show();
        }
    }
}