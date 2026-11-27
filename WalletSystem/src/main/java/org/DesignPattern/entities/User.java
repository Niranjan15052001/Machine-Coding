package org.DesignPattern.entities;

import java.util.List;

public class User {
    private final String id;
    private final String name;
    private List<Transaction> trasnaction;
    private volatile Wallet wallet;

    public User(String id, String name, Wallet wallet) {
        this.id = id;
        this.name = name;
        this.wallet = wallet;
    }

    public String getName() {
        return name;
    }

    public List<Transaction> getTrasnaction() {
        return trasnaction;
    }

    public String getId() {
        return id;
    }

    public Wallet getWallet() {
        return wallet;
    }
}
