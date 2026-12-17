package com.example.simplebank;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

// Written with the help of an AI tool (Claude, Anthropic) - see bibliography [AI-1] in the project book.
// Registration: creates the user in Firebase Authentication,
// then the documents users/{uid} and accounts/{uid} (balance 0, debt 0) in Firestore.
public class RegisterActivity extends AppCompatActivity {

    private EditText etFullName, etEmail, etPassword, etConfirm;
    private Button btnRegister;
    private FirebaseAuth auth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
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
        auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    String uid = result.getUser().getUid();
                    saveUserAndAccount(new User(uid, fullName, email));
                })
                .addOnFailureListener(e -> {
                    btnRegister.setEnabled(true);
                    Toast.makeText(this, getString(R.string.msg_register_failed, e.getMessage()),
                            Toast.LENGTH_LONG).show();
                });
    }

    // A batch writes both documents together: both are saved, or none
    private void saveUserAndAccount(User user) {
        Map<String, Object> account = new HashMap<>();
        account.put("balance", 0L);
        account.put("debt", 0L);

        WriteBatch batch = db.batch();
        batch.set(db.collection("users").document(user.getUid()), user);
        batch.set(db.collection("accounts").document(user.getUid()), account);
        batch.commit()
                .addOnSuccessListener(unused -> {
                    Intent intent = new Intent(this, HomeActivity.class);
                    // Back from the home screen must not return to registration or login
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                })
                .addOnFailureListener(e -> {
                    btnRegister.setEnabled(true);
                    Toast.makeText(this, getString(R.string.msg_register_failed, e.getMessage()),
                            Toast.LENGTH_LONG).show();
                });
    }
}
