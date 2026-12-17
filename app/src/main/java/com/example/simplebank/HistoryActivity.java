package com.example.simplebank;

import com.example.simplebank.model.Transaction;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.simplebank.services.AuthService;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

// Written with the help of an AI tool (Claude, Anthropic) - see bibliography [AI-1] in the project book.
// All the operations, newest first, with a filter: all / money in / money out / loans.
public class HistoryActivity extends AppCompatActivity {

    private Spinner spFilter;
    private RecyclerView rvHistory;
    private TextView tvEmpty;

    private final List<Transaction> allItems = new ArrayList<>();   // everything from Firestore
    private final List<Transaction> shownItems = new ArrayList<>(); // after the filter
    private TransactionAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);
        initViews();
        setupListeners();
        loadHistory();
    }

    private void initViews() {
        spFilter = findViewById(R.id.spFilter);
        rvHistory = findViewById(R.id.rvHistory);
        tvEmpty = findViewById(R.id.tvEmpty);

        ArrayAdapter<CharSequence> filterAdapter = ArrayAdapter.createFromResource(this,
                R.array.history_filters, android.R.layout.simple_spinner_item);
        filterAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spFilter.setAdapter(filterAdapter);

        adapter = new TransactionAdapter(shownItems);
        rvHistory.setLayoutManager(new LinearLayoutManager(this));
        rvHistory.setAdapter(adapter);
    }

    private void setupListeners() {
        spFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                applyFilter();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void loadHistory() {
        String uid = AuthService.getInstance().getUid();
        FirebaseFirestore.getInstance()
                .collection("accounts").document(uid).collection("transactions")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(200)
                .get()
                .addOnSuccessListener(result -> {
                    allItems.clear();
                    allItems.addAll(result.toObjects(Transaction.class));
                    applyFilter();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, getString(R.string.msg_error, e.getMessage()),
                                Toast.LENGTH_LONG).show());
    }

    // 0 = all, 1 = money in, 2 = money out, 3 = loans and repayments
    private void applyFilter() {
        int filter = spFilter.getSelectedItemPosition();
        shownItems.clear();
        for (Transaction t : allItems) {
            boolean isLoan = Transaction.LOAN.equals(t.getType()) || Transaction.REPAY.equals(t.getType());
            if (filter == 0
                    || (filter == 1 && t.addsMoney())
                    || (filter == 2 && !t.addsMoney())
                    || (filter == 3 && isLoan)) {
                shownItems.add(t);
            }
        }
        adapter.notifyDataSetChanged();
        tvEmpty.setVisibility(shownItems.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
