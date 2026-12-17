package com.example.simplebank;

import com.example.simplebank.model.Transaction;

import android.Manifest;
import android.app.AlarmManager;
import android.app.DatePickerDialog;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.simplebank.services.AuthService;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

// Written with the help of an AI tool (Claude, Anthropic) - see bibliography [AI-1] in the project book.
// Take a loan, repay it, and set a reminder to repay (AlarmManager + notification).
public class LoanActivity extends AppCompatActivity {

    private TextView tvBalance, tvDebt, tvReminder;
    private EditText etAmount;
    private Button btnTakeLoan, btnRepay, btnReminder;

    private FirebaseFirestore db;
    private DocumentReference accountRef;
    private ListenerRegistration accountListener;
    private long debt;

    private SharedPreferences prefs;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US);
    private long reminderTime; // the time the user picked

    // From Android 13 the user must allow notifications. The answer comes back here.
    private final ActivityResultLauncher<String> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    setReminder();
                } else {
                    Toast.makeText(this, R.string.msg_notifications_denied, Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_loan);
        db = FirebaseFirestore.getInstance();
        String uid = AuthService.getInstance().getUid();
        accountRef = db.collection("accounts").document(uid);
        prefs = getSharedPreferences("settings", MODE_PRIVATE);
        initViews();
        setupListeners();
        showReminder();
    }

    private void initViews() {
        tvBalance = findViewById(R.id.tvBalance);
        tvDebt = findViewById(R.id.tvDebt);
        tvReminder = findViewById(R.id.tvReminder);
        etAmount = findViewById(R.id.etAmount);
        btnTakeLoan = findViewById(R.id.btnTakeLoan);
        btnRepay = findViewById(R.id.btnRepay);
        btnReminder = findViewById(R.id.btnReminder);
    }

    private void setupListeners() {
        btnTakeLoan.setOnClickListener(v -> takeLoan());
        btnRepay.setOnClickListener(v -> repay());
        btnReminder.setOnClickListener(v -> pickDate());
    }

    @Override
    protected void onStart() {
        super.onStart();
        accountListener = accountRef.addSnapshotListener((snapshot, error) -> {
            if (error != null || snapshot == null || !snapshot.exists()) {
                return;
            }
            debt = snapshot.getLong("debt");
            tvBalance.setText(getString(R.string.loan_balance, snapshot.getLong("balance")));
            tvDebt.setText(getString(R.string.loan_debt, debt));
        });
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (accountListener != null) {
            accountListener.remove();
        }
    }

    // Returns the amount in whole shekels, or -1 (and shows an error) if it is not valid
    private long readAmount() {
        try {
            long amount = Long.parseLong(etAmount.getText().toString().trim());
            if (amount > 0 && amount <= 100_000) {
                return amount;
            }
        } catch (NumberFormatException e) {
            // not a number
        }
        etAmount.setError(getString(R.string.error_loan_amount));
        return -1;
    }

    // ---------- Loan and repayment (Firestore transactions) ----------

    // A loan adds the amount to the balance and to the debt
    private void takeLoan() {
        long amount = readAmount();
        if (amount == -1) {
            return;
        }
        db.runTransaction(transaction -> {
            DocumentSnapshot account = transaction.get(accountRef);
            long balance = account.getLong("balance");
            long oldDebt = account.getLong("debt");
            transaction.update(accountRef, "balance", balance + amount, "debt", oldDebt + amount);
            transaction.set(accountRef.collection("transactions").document(),
                    new Transaction(Transaction.LOAN, amount, "", ""));
            return null;
        }).addOnSuccessListener(unused -> {
            etAmount.setText("");
            Toast.makeText(this, getString(R.string.msg_loan_done, amount), Toast.LENGTH_SHORT).show();
        }).addOnFailureListener(e ->
                Toast.makeText(this, getString(R.string.msg_error, e.getMessage()), Toast.LENGTH_LONG).show());
    }

    // A repayment takes the amount from the balance and from the debt
    private void repay() {
        long amount = readAmount();
        if (amount == -1) {
            return;
        }
        db.runTransaction(transaction -> {
            DocumentSnapshot account = transaction.get(accountRef);
            long balance = account.getLong("balance");
            long oldDebt = account.getLong("debt");
            if (amount > oldDebt) {
                throw new FirebaseFirestoreException(getString(R.string.error_repay_too_much),
                        FirebaseFirestoreException.Code.ABORTED);
            }
            if (amount > balance) {
                throw new FirebaseFirestoreException(getString(R.string.error_not_enough_money),
                        FirebaseFirestoreException.Code.ABORTED);
            }
            transaction.update(accountRef, "balance", balance - amount, "debt", oldDebt - amount);
            transaction.set(accountRef.collection("transactions").document(),
                    new Transaction(Transaction.REPAY, amount, "", ""));
            return null;
        }).addOnSuccessListener(unused -> {
            etAmount.setText("");
            Toast.makeText(this, getString(R.string.msg_repay_done, amount), Toast.LENGTH_SHORT).show();
        }).addOnFailureListener(e ->
                Toast.makeText(this, getString(R.string.msg_error, e.getMessage()), Toast.LENGTH_LONG).show());
    }

    // ---------- Reminder ----------

    // Step 1: pick a date. Step 2 (pickTime) opens when the date is chosen.
    private void pickDate() {
        Calendar now = Calendar.getInstance();
        new DatePickerDialog(this, (view, year, month, day) -> pickTime(year, month, day),
                now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void pickTime(int year, int month, int day) {
        Calendar now = Calendar.getInstance();
        new TimePickerDialog(this, (view, hour, minute) -> {
            Calendar chosen = Calendar.getInstance();
            chosen.set(year, month, day, hour, minute, 0);
            reminderTime = chosen.getTimeInMillis();
            if (reminderTime <= System.currentTimeMillis()) {
                Toast.makeText(this, R.string.msg_reminder_future, Toast.LENGTH_LONG).show();
                return;
            }
            checkPermissionAndSetReminder();
        }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), true).show();
    }

    private void checkPermissionAndSetReminder() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            return;
        }
        setReminder();
    }

    // AlarmManager wakes up ReminderReceiver at the chosen time, even if the app is closed
    private void setReminder() {
        Intent intent = new Intent(this, ReminderReceiver.class);
        intent.putExtra("debt", debt);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(this, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager alarmManager = (AlarmManager) getSystemService(ALARM_SERVICE);
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminderTime, pendingIntent);

        prefs.edit().putLong("reminder_time", reminderTime).apply();
        showReminder();
        Toast.makeText(this, R.string.msg_reminder_set, Toast.LENGTH_SHORT).show();
    }

    private void showReminder() {
        long time = prefs.getLong("reminder_time", 0);
        if (time > System.currentTimeMillis()) {
            tvReminder.setText(getString(R.string.reminder_at, dateFormat.format(new Date(time))));
        } else {
            tvReminder.setText(R.string.reminder_none);
        }
    }
}
