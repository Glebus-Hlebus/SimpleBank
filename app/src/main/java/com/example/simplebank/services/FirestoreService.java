package com.example.simplebank.services;

import com.example.simplebank.model.User;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.HashMap;
import java.util.Map;

// Written with the help of an AI tool (Claude, Anthropic) - see bibliography [AI-1] in the project book.
// Saving and reading the user in Cloud Firestore.
// Singleton: the whole app uses one object, taken with FirestoreService.getInstance().
// The money screens (transfer, loan) use Firestore transactions directly, see the project book.
public class FirestoreService {

    private static FirestoreService instance;
    private final FirebaseFirestore db;

    private FirestoreService() {
        db = FirebaseFirestore.getInstance();
    }

    public static synchronized FirestoreService getInstance() {
        if (instance == null) {
            instance = new FirestoreService();
        }
        return instance;
    }

    // Saves users/{uid} and an empty account accounts/{uid} (balance 0, debt 0).
    // A batch writes both documents together: both are saved, or none.
    public void saveUser(User user, SaveCallback callback) {
        Map<String, Object> account = new HashMap<>();
        account.put("balance", 0L);
        account.put("debt", 0L);

        WriteBatch batch = db.batch();
        batch.set(db.collection("users").document(user.getUid()), user);
        batch.set(db.collection("accounts").document(user.getUid()), account);
        batch.commit()
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(callback::onError);
    }

    public void loadUser(String uid, UserCallback callback) {
        db.collection("users").document(uid).get()
                .addOnSuccessListener(document -> {
                    User user = document.toObject(User.class);
                    if (user == null) {
                        callback.onError(new Exception("User not found"));
                    } else {
                        callback.onSuccess(user);
                    }
                })
                .addOnFailureListener(callback::onError);
    }

    public void updateName(String uid, String fullName, SaveCallback callback) {
        db.collection("users").document(uid).update("fullName", fullName)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(callback::onError);
    }
}
