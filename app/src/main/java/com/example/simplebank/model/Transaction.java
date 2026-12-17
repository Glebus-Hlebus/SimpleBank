package com.example.simplebank.model;

// Written with the help of an AI tool (Claude, Anthropic) - see bibliography [AI-1] in the project book.
// One operation in the account. Saved in Firestore as accounts/{uid}/transactions/{id}.
// The amount is in whole shekels and is always positive; the type says if money came in or went out.
public class Transaction {

    public static final String TRANSFER_IN = "TRANSFER_IN";
    public static final String TRANSFER_OUT = "TRANSFER_OUT";
    public static final String LOAN = "LOAN";
    public static final String REPAY = "REPAY";

    private String type;
    private long amount;
    private String counterpartEmail;
    private String note;
    private long timestamp;

    public Transaction() {
    }

    public Transaction(String type, long amount, String counterpartEmail, String note) {
        this.type = type;
        this.amount = amount;
        this.counterpartEmail = counterpartEmail;
        this.note = note;
        this.timestamp = System.currentTimeMillis();
    }

    // Money that came into the account: a transfer from someone, or a loan.
    // (Not called "isIncome", because Firestore would save every "is..." method as a field.)
    public boolean addsMoney() {
        return TRANSFER_IN.equals(type) || LOAN.equals(type);
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public long getAmount() {
        return amount;
    }

    public void setAmount(long amount) {
        this.amount = amount;
    }

    public String getCounterpartEmail() {
        return counterpartEmail;
    }

    public void setCounterpartEmail(String counterpartEmail) {
        this.counterpartEmail = counterpartEmail;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
}
