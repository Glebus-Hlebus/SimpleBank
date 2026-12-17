package com.example.simplebank;

import com.example.simplebank.model.User;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.example.simplebank.services.AuthService;
import com.example.simplebank.services.FirestoreService;
import com.example.simplebank.services.SaveCallback;
import com.example.simplebank.services.UserCallback;

// Written with the help of an AI tool (Claude, Anthropic) - see bibliography [AI-1] in the project book.
// Profile: change the full name (FirestoreService), turn reminders on/off (SharedPreferences), sign out.
public class ProfileActivity extends AppCompatActivity {

    private EditText etFullName;
    private TextView tvEmail;
    private SwitchCompat switchNotifications;
    private Button btnSave, btnLogout;

    private String uid;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);
        uid = AuthService.getInstance().getUid();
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
        tvEmail.setText(AuthService.getInstance().getEmail());
        switchNotifications.setChecked(prefs.getBoolean("notifications", true));
        FirestoreService.getInstance().loadUser(uid, new UserCallback() {
            @Override
            public void onSuccess(User user) {
                etFullName.setText(user.getFullName());
            }

            @Override
            public void onError(Exception error) {
                Toast.makeText(ProfileActivity.this, getString(R.string.msg_error, error.getMessage()),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void saveName() {
        String fullName = etFullName.getText().toString().trim();
        if (fullName.length() < 2) {
            etFullName.setError(getString(R.string.error_full_name));
            return;
        }
        FirestoreService.getInstance().updateName(uid, fullName, new SaveCallback() {
            @Override
            public void onSuccess() {
                Toast.makeText(ProfileActivity.this, R.string.msg_profile_saved, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(Exception error) {
                Toast.makeText(ProfileActivity.this, getString(R.string.msg_error, error.getMessage()),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void logout() {
        AuthService.getInstance().logout();
        Intent intent = new Intent(this, LoginActivity.class);
        // Clear all the screens, so Back does not return into the account
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}
