package com.example.simplebank;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

// Written with the help of an AI tool (Claude, Anthropic) - see bibliography [AI-1] in the project book.
// Profile: change the full name (Firestore), turn reminders on/off (SharedPreferences), sign out.
public class ProfileActivity extends AppCompatActivity {

    private EditText etFullName;
    private TextView tvEmail;
    private SwitchCompat switchNotifications;
    private Button btnSave, btnLogout;

    private DocumentReference userRef;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);
        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        userRef = FirebaseFirestore.getInstance().collection("users").document(uid);
        prefs = getSharedPreferences("settings", MODE_PRIVATE);
        initViews();
        setupListeners();
        loadProfile();
    }

    private void initViews() {
        etFullName = findViewById(R.id.etFullName);
        tvEmail = findViewById(R.id.tvEmail);
        switchNotifications = findViewById(R.id.switchNotifications);
        btnSave = findViewById(R.id.btnSave);
        btnLogout = findViewById(R.id.btnLogout);
    }

    private void setupListeners() {
        btnSave.setOnClickListener(v -> saveName());
        btnLogout.setOnClickListener(v -> logout());
        switchNotifications.setOnCheckedChangeListener((button, checked) ->
                prefs.edit().putBoolean("notifications", checked).apply());
    }

    private void loadProfile() {
        tvEmail.setText(FirebaseAuth.getInstance().getCurrentUser().getEmail());
        switchNotifications.setChecked(prefs.getBoolean("notifications", true));
        userRef.get().addOnSuccessListener(document -> {
            User user = document.toObject(User.class);
            if (user != null) {
                etFullName.setText(user.getFullName());
            }
        });
    }

    private void saveName() {
        String fullName = etFullName.getText().toString().trim();
        if (fullName.length() < 2) {
            etFullName.setError(getString(R.string.error_full_name));
            return;
        }
        userRef.update("fullName", fullName)
                .addOnSuccessListener(unused ->
                        Toast.makeText(this, R.string.msg_profile_saved, Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e ->
                        Toast.makeText(this, getString(R.string.msg_error, e.getMessage()),
                                Toast.LENGTH_LONG).show());
    }

    private void logout() {
        FirebaseAuth.getInstance().signOut();
        Intent intent = new Intent(this, LoginActivity.class);
        // Clear all the screens, so Back does not return into the account
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}
