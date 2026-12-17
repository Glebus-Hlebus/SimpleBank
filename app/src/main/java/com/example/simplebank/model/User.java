package com.example.simplebank.model;

// Written with the help of an AI tool (Claude, Anthropic) - see bibliography [AI-1] in the project book.
// One user of the bank. Saved in Firestore as users/{uid}.
// Firestore needs the empty constructor and the getters/setters (toObject).
public class User {

    private String uid;
    private String fullName;
    private String email;

    public User() {
    }

    public User(String uid, String fullName, String email) {
        this.uid = uid;
        this.fullName = fullName;
        this.email = email;
    }

    public String getUid() {
        return uid;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
