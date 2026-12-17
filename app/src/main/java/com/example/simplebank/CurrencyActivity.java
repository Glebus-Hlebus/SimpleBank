package com.example.simplebank;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

// Written with the help of an AI tool (Claude, Anthropic) - see bibliography [AI-1] in the project book.
// Exchange rates from the internet (Frankfurter API) and a shekel converter.
// The last answer is saved in SharedPreferences, so the rates are shown also without internet.
public class CurrencyActivity extends AppCompatActivity {

    private static final String RATES_URL = "https://api.frankfurter.dev/v1/latest?base=ILS";

    private EditText etAmount;
    private Spinner spCurrency;
    private TextView tvResult, tvStatus;
    private Button btnRefresh;
    private ListView lvRates;

    private final List<String> codes = new ArrayList<>();  // "USD", "EUR", ...
    private final List<Double> values = new ArrayList<>(); // how much of it you get for 1 shekel
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_currency);
        prefs = getSharedPreferences("settings", MODE_PRIVATE);
        initViews();
        setupListeners();
        downloadRates();
    }

    private void initViews() {
        etAmount = findViewById(R.id.etAmount);
        spCurrency = findViewById(R.id.spCurrency);
        tvResult = findViewById(R.id.tvResult);
        tvStatus = findViewById(R.id.tvStatus);
        btnRefresh = findViewById(R.id.btnRefresh);
        lvRates = findViewById(R.id.lvRates);
    }

    private void setupListeners() {
        btnRefresh.setOnClickListener(v -> downloadRates());

        // The result is calculated again after every typed character
        etAmount.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                convert();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        spCurrency.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                convert();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    // Internet must not be used on the main thread, so the download runs in a new Thread.
    // runOnUiThread brings the answer back to the screen.
    private void downloadRates() {
        btnRefresh.setEnabled(false);
        tvStatus.setText(R.string.currency_loading);
        new Thread(() -> {
            try {
                String json = download(RATES_URL);
                prefs.edit().putString("rates_json", json).apply();
                runOnUiThread(() -> showRates(json, false));
            } catch (Exception e) {
                String saved = prefs.getString("rates_json", null);
                runOnUiThread(() -> {
                    if (saved != null) {
                        showRates(saved, true);
                    } else {
                        btnRefresh.setEnabled(true);
                        tvStatus.setText(R.string.currency_failed);
                        Toast.makeText(this, R.string.currency_failed, Toast.LENGTH_LONG).show();
                    }
                });
            }
        }).start();
    }

    private String download(String address) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(10000);
        try {
            BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
            StringBuilder text = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                text.append(line);
            }
            reader.close();
            return text.toString();
        } finally {
            connection.disconnect();
        }
    }

    // The answer looks like: {"date":"2026-12-17","rates":{"EUR":0.25,"USD":0.27,...}}
    private void showRates(String json, boolean fromSavedCopy) {
        btnRefresh.setEnabled(true);
        try {
            JSONObject root = new JSONObject(json);
            JSONObject rates = root.getJSONObject("rates");

            List<String> newCodes = new ArrayList<>();
            Iterator<String> keys = rates.keys();
            while (keys.hasNext()) {
                newCodes.add(keys.next());
            }
            Collections.sort(newCodes);

            codes.clear();
            values.clear();
            List<String> lines = new ArrayList<>();
            for (String code : newCodes) {
                double value = rates.getDouble(code);
                codes.add(code);
                values.add(value);
                lines.add(String.format(Locale.US, "1 ₪ = %.4f %s", value, code));
            }

            lvRates.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, lines));
            ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this,
                    android.R.layout.simple_spinner_item, codes);
            spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spCurrency.setAdapter(spinnerAdapter);
            if (codes.contains("USD")) {
                spCurrency.setSelection(codes.indexOf("USD"));
            }

            String date = root.optString("date");
            tvStatus.setText(getString(fromSavedCopy ? R.string.currency_saved : R.string.currency_fresh, date));
        } catch (JSONException e) {
            tvStatus.setText(R.string.currency_failed);
        }
    }

    private void convert() {
        int position = spCurrency.getSelectedItemPosition();
        String text = etAmount.getText().toString().trim();
        if (position < 0 || position >= values.size() || text.isEmpty()) {
            tvResult.setText("");
            return;
        }
        try {
            double shekels = Double.parseDouble(text);
            double result = shekels * values.get(position);
            tvResult.setText(String.format(Locale.US, "%.2f ₪ = %.2f %s",
                    shekels, result, codes.get(position)));
        } catch (NumberFormatException e) {
            tvResult.setText(R.string.error_amount);
        }
    }
}
