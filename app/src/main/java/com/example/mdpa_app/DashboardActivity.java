package com.example.mdpa_app;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class DashboardActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        TextView tvHello = findViewById(R.id.tvHello);
        ImageButton btnProfile = findViewById(R.id.btnProfile);

        SharedPreferences sp = getSharedPreferences("mdpa_prefs", MODE_PRIVATE);
        String name = sp.getString("logged_name", "User");
        tvHello.setText(getString(R.string.dashboard_hello, name));

        btnProfile.setOnClickListener(v ->
                startActivity(new Intent(DashboardActivity.this, ProfileActivity.class)));

        // Projects opens My Projects, Requirements opens the drawer + tabs screen
        findViewById(R.id.cardProjects).setOnClickListener(v ->
                startActivity(new Intent(this, MyProjectsActivity.class)));
        findViewById(R.id.cardRequirements).setOnClickListener(v ->
                startActivity(new Intent(this, HomeActivity.class)));

        // Use Cases diagram
        findViewById(R.id.cardUseCases).setOnClickListener(v -> {
            Intent i = new Intent(this, DiagramActivity.class);
            i.putExtra("mode", "usecases");
            startActivity(i);
        });

        // Class Diagram
        findViewById(R.id.cardClass).setOnClickListener(v -> {
            Intent i = new Intent(this, DiagramActivity.class);
            i.putExtra("mode", "classes");
            startActivity(i);
        });

        // OOP concepts used in the project
        findViewById(R.id.cardConcepts).setOnClickListener(v ->
                startActivity(new Intent(this, ConceptsActivity.class)));

        // Mini web browser
        findViewById(R.id.cardWeb).setOnClickListener(v ->
                startActivity(new Intent(this, WebBrowserActivity.class)));

        // Web service (GET and POST)
        findViewById(R.id.cardService).setOnClickListener(v ->
                startActivity(new Intent(this, WebServiceActivity.class)));

        // Cloud sync
        findViewById(R.id.cardCloud).setOnClickListener(v ->
                startActivity(new Intent(this, CloudSyncActivity.class)));

        // Templates and Progress
        findViewById(R.id.cardTemplates).setOnClickListener(v ->
                startActivity(new Intent(this, TemplatesActivity.class)));
        findViewById(R.id.cardProgress).setOnClickListener(v ->
                startActivity(new Intent(this, ProgressActivity.class)));
    }
}