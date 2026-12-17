package com.example.simplebank;

import com.example.simplebank.model.User;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.simplebank.services.AuthCallback;
import com.example.simplebank.services.AuthService;
import com.example.simplebank.services.FirestoreService;
import com.example.simplebank.services.SaveCallback;

import java.util.Locale;

// Written with the help of an AI tool (Claude, Anthropic) - see bibliography [AI-1] in the project book.
// Registration: AuthService creates the user in Firebase Authentication,
// then FirestoreService saves the documents users/{uid} and accounts/{uid} (balance 0, debt 0) in Firestore.
public class RegisterActivity extends AppCompatActivity {

    private EditText etFullName, etEmail, etPassword, etConfirm;
    private Button btnRegister;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        initViews();
        setupListeners();
    }

    private void initViews() {
        etFullName = findViewById(R.id.etFullName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etConfirm = findViewById(R.id.etConfirm);
        btnRegister = findViewById(R.id.btnRegister);
    }

    private void setupListeners() {
        btnRegister.setOnClickListener(v -> register());
    }

    private boolean validateForm() {
        boolean valid = true;
        if (etFullName.getText().toString().trim().length() < 2) {
            etFullName.setError(getString(R.string.error_full_name));
            valid = false;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(etEmail.getText().toString().trim()).matches()) {
            etEmail.setError(getString(R.string.error_email));
            valid = false;
        }
        String password = etPassword.getText().toString();
        if (password.length() < 6) {
            etPassword.setError(getString(R.string.error_password_short));
            valid = false;
        }
        if (!password.equals(etConfirm.getText().toString())) {
            etConfirm.setError(getString(R.string.error_password_match));
            valid = false;
        }
        return valid;
    }

    private void register() {
        if (!validateForm()) {
            return;
        }
        String fullName = etFullName.getText().toString().trim();
        // The email is saved in lower case, so the transfer screen can find it
        String email = etEmail.getText().toString().trim().toLowerCase(Locale.ROOT);
        String password = etPassword.getText().toString();

        btnRegister.setEnabled(false);
        AuthService.getInstance().register(email, password, new AuthCallback() {
            @Override
            public void onSuccess(String uid) {
                saveUser(new User(uid, fullName, email));
            }

            @Override
            public void onError(Exception error) {
                showError(error);
            }
        });
    }

    private void saveUser(User user) {
        FirestoreService.getInstance().saveUser(user, new SaveCallback() {
            @Override
            public void onSuccess() {
                Toast.makeText(RegisterActivity.this, R.string.msg_register_ok, Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(RegisterActivity.this, HomeActivity.class);
                // Back from the home screen must not return to registration or login
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
            }

            @Override
            public void onError(Exception error) {
                showError(error);
            }
        });
    }

    private void showError(Exception error) {
        btnRegister.setEnabled(true);
        Toast.makeText(this, getString(R.string.msg_register_failed, error.getMessage()),
                Toast.LENGTH_LONG).show();
    }
}
