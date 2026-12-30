package com.example.mdpa_app;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class ResetPasswordActivity extends AppCompatActivity {

    TextInputLayout tilNew, tilConfirm;
    TextInputEditText etNew, etConfirm;
    Button btnReset;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reset_password);

        tilNew = findViewById(R.id.tilNew);
        tilConfirm = findViewById(R.id.tilConfirm);
        etNew = findViewById(R.id.etNew);
        etConfirm = findViewById(R.id.etConfirm);
        btnReset = findViewById(R.id.btnReset);

        btnReset.setOnClickListener(v -> resetPassword());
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

    private void resetPassword() {
        String pass = etNew.getText().toString();
        String confirm = etConfirm.getText().toString();

        tilNew.setError(null);
        tilConfirm.setError(null);

        String passError = checkPassword(pass);
        if (passError != null) {
            tilNew.setError(passError);
            return;
        }

        if (!pass.equals(confirm)) {
            tilConfirm.setError("Passwords do not match");
            return;
        }

        SharedPreferences sp = getSharedPreferences("mdpa_prefs", MODE_PRIVATE);
        sp.edit().putString("password", pass).apply();

        Toast.makeText(this, "Password updated, please login", Toast.LENGTH_SHORT).show();

        Intent i = new Intent(this, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
    }
}