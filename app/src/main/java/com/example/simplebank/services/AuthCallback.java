package com.example.simplebank.services;

// Written with the help of an AI tool (Claude, Anthropic) - see bibliography [AI-1] in the project book.
// The answer of AuthService: Firebase works in the background,
// so the screen gets the result later through this interface.
public interface AuthCallback {
    void onSuccess(String uid);

    void onError(Exception error);
}
