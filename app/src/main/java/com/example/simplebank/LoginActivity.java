package com.example.simplebank;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.FirebaseApp;
import com.example.simplebank.services.AuthCallback;
import com.example.simplebank.services.AuthService;

// Written with the help of an AI tool (Claude, Anthropic) - see bibliography [AI-1] in the project book.
// The first screen: sign in with email and password through AuthService.
public class LoginActivity extends AppCompatActivity {

    private EditText etEmail, etPassword;
    private Button btnLogin, btnGoRegister;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        initViews();

        // Without app/google-services.json Firebase does not start, so we can not sign in
        if (FirebaseApp.getApps(this).isEmpty()) {
            Toast.makeText(this, R.string.msg_firebase_not_connected, Toast.LENGTH_LONG).show();
            btnLogin.setEnabled(false);
            btnGoRegister.setEnabled(false);
            return;
        }

        // Already signed in from last time: go straight to the home screen
        if (AuthService.getInstance().isLoggedIn()) {
            openHome();
            return;
        }
        setupListeners();
    }

    private void initViews() {
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnGoRegister = findViewById(R.id.btnGoRegister);
    }

    private void setupListeners() {
        btnLogin.setOnClickListener(v -> login());
        btnGoRegister.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void login() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        boolean valid = true;
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError(getString(R.string.error_email));
            valid = false;
        }
        if (password.isEmpty()) {
            etPassword.setError(getString(R.string.error_password_empty));
            valid = false;
        }
        if (!valid) {
            return;
        }

        btnLogin.setEnabled(false);
        AuthService.getInstance().login(email, password, new AuthCallback() {
            @Override
            public void onSuccess(String uid) {
                openHome();
            }

            @Override
            public void onError(Exception error) {
                btnLogin.setEnabled(true);
                Toast.makeText(LoginActivity.this, R.string.msg_login_failed, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void openHome() {
        startActivity(new Intent(this, HomeActivity.class));
        finish();
    }
}
