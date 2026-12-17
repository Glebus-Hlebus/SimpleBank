package com.example.simplebank;

import com.example.simplebank.model.Transaction;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.simplebank.services.AuthService;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Written with the help of an AI tool (Claude, Anthropic) - see bibliography [AI-1] in the project book.
// The main screen: balance and debt (updated in real time), buttons to all screens,
// and the last 5 operations. The menu has "profile" and "sign out".
public class HomeActivity extends AppCompatActivity {

    private TextView tvBalance, tvDebt, tvEmpty;
    private Button btnTransfer, btnLoan, btnHistory, btnCurrency, btnAssistant;
    private RecyclerView rvRecent;

    private final List<Transaction> recent = new ArrayList<>();
    private TransactionAdapter adapter;

    private FirebaseFirestore db;
    private DocumentReference accountRef;
    private ListenerRegistration accountListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        if (!AuthService.getInstance().isLoggedIn()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        String uid = AuthService.getInstance().getUid();
        db = FirebaseFirestore.getInstance();
        accountRef = db.collection("accounts").document(uid);

        initViews();
        setupListeners();
    }

    private void initViews() {
        tvBalance = findViewById(R.id.tvBalance);
        tvDebt = findViewById(R.id.tvDebt);
        tvEmpty = findViewById(R.id.tvEmpty);
        btnTransfer = findViewById(R.id.btnTransfer);
        btnLoan = findViewById(R.id.btnLoan);
        btnHistory = findViewById(R.id.btnHistory);
        btnCurrency = findViewById(R.id.btnCurrency);
        btnAssistant = findViewById(R.id.btnAssistant);
        rvRecent = findViewById(R.id.rvRecent);

        adapter = new TransactionAdapter(recent);
        rvRecent.setLayoutManager(new LinearLayoutManager(this));
        rvRecent.setAdapter(adapter);
    }

    private void setupListeners() {
        btnTransfer.setOnClickListener(v -> startActivity(new Intent(this, TransferActivity.class)));
        btnLoan.setOnClickListener(v -> startActivity(new Intent(this, LoanActivity.class)));
        btnHistory.setOnClickListener(v -> startActivity(new Intent(this, HistoryActivity.class)));
        btnCurrency.setOnClickListener(v -> startActivity(new Intent(this, CurrencyActivity.class)));
        btnAssistant.setOnClickListener(v -> startActivity(new Intent(this, AssistantActivity.class)));
    }

    // Real-time update: the listener runs every time the account changes,
    // also when another user sends us money. It is removed in onStop.
    @Override
    protected void onStart() {
        super.onStart();
        if (accountRef == null) {
            return;
        }
        accountListener = accountRef.addSnapshotListener((snapshot, error) -> {
            if (error != null || snapshot == null) {
                return;
            }
            if (!snapshot.exists()) {
                createEmptyAccount();
                return;
            }
            long balance = snapshot.getLong("balance");
            long debt = snapshot.getLong("debt");
            tvBalance.setText(getString(R.string.money, balance));
            tvDebt.setText(getString(R.string.home_debt, debt));
            loadRecent();
        });
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (accountListener != null) {
            accountListener.remove();
        }
    }

    // If the registration stopped in the middle (no internet), the account is created here
    private void createEmptyAccount() {
        Map<String, Object> account = new HashMap<>();
        account.put("balance", 0L);
        account.put("debt", 0L);
        accountRef.set(account);
    }

    private void loadRecent() {
        accountRef.collection("transactions")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(5)
                .get()
                .addOnSuccessListener(result -> {
                    recent.clear();
                    recent.addAll(result.toObjects(Transaction.class));
                    adapter.notifyDataSetChanged();
                    tvEmpty.setVisibility(recent.isEmpty() ? View.VISIBLE : View.GONE);
                });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_home, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_profile) {
            startActivity(new Intent(this, ProfileActivity.class));
            return true;
        }
        if (item.getItemId() == R.id.action_logout) {
            AuthService.getInstance().logout();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
