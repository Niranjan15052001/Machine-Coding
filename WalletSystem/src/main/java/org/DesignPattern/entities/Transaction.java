package org.DesignPattern.entities;

import java.math.BigDecimal;
import java.util.UUID;

public class Transaction {
    private final UUID id;
    private final User user;
    private final TransactionType type;
    private TrasnactionStatus status;
    private final BigDecimal amount;

    public BigDecimal getAmount() {
        return amount;
    }

    public UUID getId() {
        return id;
    }

    public Transaction(User user, TransactionType type, BigDecimal amount) {
        this.user = user;
        this.type = type;
        this.id = UUID.randomUUID();
        this.amount = amount;
    }

    public TransactionType getType() {
        return type;
    }

    public User getUser() {
        return user;
    }

    public synchronized TrasnactionStatus getStatus() {
        return status;
    }

    public synchronized void setStatus(TrasnactionStatus status) {
        this.status = status;
    }
}

