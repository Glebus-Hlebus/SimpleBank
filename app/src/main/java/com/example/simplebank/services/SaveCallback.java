package com.example.simplebank.services;

// Written with the help of an AI tool (Claude, Anthropic) - see bibliography [AI-1] in the project book.
// The answer of FirestoreService after a document was written.
public interface SaveCallback {
    void onSuccess();

    void onError(Exception error);
}
