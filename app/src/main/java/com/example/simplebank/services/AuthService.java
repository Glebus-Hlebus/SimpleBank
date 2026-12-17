package com.example.simplebank.services;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

// Written with the help of an AI tool (Claude, Anthropic) - see bibliography [AI-1] in the project book.
// All the work with Firebase Authentication in one place.
// Singleton: the whole app uses one object, taken with AuthService.getInstance().
public class AuthService {

    private static AuthService instance;
    private final FirebaseAuth auth;

    // Private constructor: nobody can write "new AuthService()"
    private AuthService() {
        auth = FirebaseAuth.getInstance();
    }

    public static synchronized AuthService getInstance() {
        if (instance == null) {
            instance = new AuthService();
        }
        return instance;
    }

    public void register(String email, String password, AuthCallback callback) {
        auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> callback.onSuccess(result.getUser().getUid()))
                .addOnFailureListener(callback::onError);
    }

    public void login(String email, String password, AuthCallback callback) {
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> callback.onSuccess(result.getUser().getUid()))
                .addOnFailureListener(callback::onError);
    }

    public boolean isLoggedIn() {
        return auth.getCurrentUser() != null;
    }

    // Returns null when nobody is signed in
    public String getUid() {
        FirebaseUser user = auth.getCurrentUser();
        return user == null ? null : user.getUid();
    }

    public String getEmail() {
        FirebaseUser user = auth.getCurrentUser();
        return user == null ? null : user.getEmail();
    }

    public void logout() {
        auth.signOut();
    }
}
