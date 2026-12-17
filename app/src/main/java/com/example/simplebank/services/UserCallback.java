package com.example.simplebank.services;

import com.example.simplebank.model.User;

// Written with the help of an AI tool (Claude, Anthropic) - see bibliography [AI-1] in the project book.
// The answer of FirestoreService.loadUser: the user that was read from the cloud.
public interface UserCallback {
    void onSuccess(User user);

    void onError(Exception error);
}
