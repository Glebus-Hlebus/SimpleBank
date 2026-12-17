package com.example.simplebank;

import com.example.simplebank.model.Transaction;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.simplebank.services.AuthService;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;

// Written with the help of an AI tool (Claude, Anthropic) - see bibliography [AI-1] in the project book.
// Financial assistant: the user's question and their last operations are sent to the
// Gemini API (generative AI), and the answer is shown in the chat.
public class AssistantActivity extends AppCompatActivity {

    private static final String GEMINI_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-flash-latest:generateContent";

    private static final String INSTRUCTIONS = "You are a friendly financial assistant in a banking "
            + "app for young people. Amounts are in Israeli shekels. Answer in Hebrew, short and simple, "
            + "using only the operations below. Do not give investment advice.";

    private TextView tvChat;
    private ScrollView scrollChat;
    private EditText etQuestion;
    private Button btnSend;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_assistant);
        initViews();
        setupListeners();

        // The key is written in local.properties and comes here through BuildConfig
        if (BuildConfig.GEMINI_API_KEY.isEmpty()) {
            tvChat.setText(R.string.msg_ai_no_key);
            btnSend.setEnabled(false);
        }
    }

    private void initViews() {
        tvChat = findViewById(R.id.tvChat);
        scrollChat = findViewById(R.id.scrollChat);
        etQuestion = findViewById(R.id.etQuestion);
        btnSend = findViewById(R.id.btnSend);
    }

    private void setupListeners() {
        btnSend.setOnClickListener(v -> send());
    }

    private void send() {
        String question = etQuestion.getText().toString().trim();
        if (question.isEmpty()) {
            etQuestion.setError(getString(R.string.error_question));
            return;
        }
        addToChat(getString(R.string.chat_me, question));
        etQuestion.setText("");
        btnSend.setEnabled(false);

        // First load the user's last operations, then ask the AI about them
        String uid = AuthService.getInstance().getUid();
        FirebaseFirestore.getInstance()
                .collection("accounts").document(uid).collection("transactions")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(30)
                .get()
                .addOnSuccessListener(result -> askGemini(question, result.toObjects(Transaction.class)))
                .addOnFailureListener(e -> {
                    btnSend.setEnabled(true);
                    addToChat(getString(R.string.msg_error, e.getMessage()));
                });
    }

    private void askGemini(String question, List<Transaction> transactions) {
        // One line for each operation, for example: "TRANSFER_OUT 50 dana@mail.com pizza"
        StringBuilder prompt = new StringBuilder("My operations, newest first:\n");
        for (Transaction t : transactions) {
            prompt.append(t.getType()).append(" ").append(t.getAmount()).append(" ")
                    .append(t.getCounterpartEmail()).append(" ").append(t.getNote()).append("\n");
        }
        prompt.append("\nQuestion: ").append(question);

        new Thread(() -> {
            try {
                String answer = callGemini(prompt.toString());
                runOnUiThread(() -> addToChat(getString(R.string.chat_ai, answer)));
            } catch (Exception e) {
                runOnUiThread(() -> addToChat(getString(R.string.msg_ai_failed)));
            }
            runOnUiThread(() -> btnSend.setEnabled(true));
        }).start();
    }

    // Sends the request to Gemini (REST + JSON) and returns the text of the answer
    private String callGemini(String prompt) throws Exception {
        JSONObject body = new JSONObject();
        body.put("systemInstruction", new JSONObject()
                .put("parts", new JSONArray().put(new JSONObject().put("text", INSTRUCTIONS))));
        body.put("contents", new JSONArray().put(new JSONObject()
                .put("role", "user")
                .put("parts", new JSONArray().put(new JSONObject().put("text", prompt)))));

        HttpURLConnection connection = (HttpURLConnection) new URL(GEMINI_URL).openConnection();
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        connection.setRequestProperty("x-goog-api-key", BuildConfig.GEMINI_API_KEY);
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(30000);
        connection.setDoOutput(true);
        try {
            OutputStream out = connection.getOutputStream();
            out.write(body.toString().getBytes(StandardCharsets.UTF_8));
            out.close();

            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8));
            StringBuilder text = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                text.append(line);
            }
            reader.close();

            // The answer is in candidates[0].content.parts[0].text
            return new JSONObject(text.toString())
                    .getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts").getJSONObject(0)
                    .getString("text").trim();
        } finally {
            connection.disconnect();
        }
    }

    private void addToChat(String line) {
        tvChat.append(line + "\n\n");
        scrollChat.post(() -> scrollChat.fullScroll(ScrollView.FOCUS_DOWN));
    }
}
