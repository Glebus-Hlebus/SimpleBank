package com.example.simplebank;

import com.example.simplebank.model.User;
import com.example.simplebank.model.Transaction;

import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;

import java.util.Locale;

// Written with the help of an AI tool (Claude, Anthropic) - see bibliography [AI-1] in the project book.
// Send money to another user by email.
// Steps: check the form -> find the user -> confirmation dialog -> Firestore transaction.
public class TransferActivity extends AppCompatActivity {

    private EditText etEmail, etAmount, etNote;
    private Button btnSend;
    private FirebaseFirestore db;
    private FirebaseUser me;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transfer);
        db = FirebaseFirestore.getInstance();
        me = FirebaseAuth.getInstance().getCurrentUser();
        initViews();
        setupListeners();
    }

    private void initViews() {
        etEmail = findViewById(R.id.etEmail);
        etAmount = findViewById(R.id.etAmount);
        etNote = findViewById(R.id.etNote);
        btnSend = findViewById(R.id.btnSend);
    }

    private void setupListeners() {
        btnSend.setOnClickListener(v -> findRecipient());
    }

    // Returns the amount in whole shekels, or -1 if the text is not a valid amount
    private long readAmount() {
        try {
            long amount = Long.parseLong(etAmount.getText().toString().trim());
            if (amount > 0 && amount <= 1_000_000) {
                return amount;
            }
        } catch (NumberFormatException e) {
            // not a number
        }
        return -1;
    }

    private void findRecipient() {
        String email = etEmail.getText().toString().trim().toLowerCase(Locale.ROOT);
        long amount = readAmount();

        boolean valid = true;
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError(getString(R.string.error_email));
            valid = false;
        } else if (email.equalsIgnoreCase(me.getEmail())) {
            etEmail.setError(getString(R.string.error_same_account));
            valid = false;
        }
        if (amount == -1) {
            etAmount.setError(getString(R.string.error_amount));
            valid = false;
        }
        if (!valid) {
            return;
        }

        btnSend.setEnabled(false);
        db.collection("users").whereEqualTo("email", email).limit(1).get()
                .addOnSuccessListener(result -> {
                    btnSend.setEnabled(true);
                    if (result.isEmpty()) {
                        etEmail.setError(getString(R.string.error_user_not_found));
                        return;
                    }
                    User recipient = result.getDocuments().get(0).toObject(User.class);
                    confirmTransfer(recipient, amount);
                })
                .addOnFailureListener(e -> {
                    btnSend.setEnabled(true);
                    Toast.makeText(this, getString(R.string.msg_error, e.getMessage()),
                            Toast.LENGTH_LONG).show();
                });
    }

    // The user sees who gets how much before the money moves
    private void confirmTransfer(User recipient, long amount) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_transfer_title)
                .setMessage(getString(R.string.dialog_transfer_message,
                        amount, recipient.getFullName(), recipient.getEmail()))
                .setPositiveButton(R.string.btn_confirm, (dialog, which) -> sendMoney(recipient, amount))
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    // A Firestore transaction: read both accounts, check the balance, then write everything.
    // If something fails, nothing is saved, so money can not disappear or appear.
    private void sendMoney(User recipient, long amount) {
        String note = etNote.getText().toString().trim();
        DocumentReference fromRef = db.collection("accounts").document(me.getUid());
        DocumentReference toRef = db.collection("accounts").document(recipient.getUid());

        btnSend.setEnabled(false);
        db.runTransaction(transaction -> {
            DocumentSnapshot from = transaction.get(fromRef);
            DocumentSnapshot to = transaction.get(toRef);
            if (!from.exists() || !to.exists()) {
                throw new FirebaseFirestoreException(getString(R.string.error_account_not_found),
                        FirebaseFirestoreException.Code.ABORTED);
            }
            long fromBalance = from.getLong("balance");
            long toBalance = to.getLong("balance");
            if (fromBalance < amount) {
                throw new FirebaseFirestoreException(getString(R.string.error_not_enough_money),
                        FirebaseFirestoreException.Code.ABORTED);
            }

            transaction.update(fromRef, "balance", fromBalance - amount);
            transaction.update(toRef, "balance", toBalance + amount);
            transaction.set(fromRef.collection("transactions").document(),
                    new Transaction(Transaction.TRANSFER_OUT, amount, recipient.getEmail(), note));
            transaction.set(toRef.collection("transactions").document(),
                    new Transaction(Transaction.TRANSFER_IN, amount, me.getEmail(), note));
            return null;
        }).addOnSuccessListener(unused -> {
            Toast.makeText(this, getString(R.string.msg_transfer_done, amount, recipient.getEmail()),
                    Toast.LENGTH_LONG).show();
            finish();
        }).addOnFailureListener(e -> {
            btnSend.setEnabled(true);
            Toast.makeText(this, getString(R.string.msg_error, e.getMessage()),
                    Toast.LENGTH_LONG).show();
        });
    }
}
