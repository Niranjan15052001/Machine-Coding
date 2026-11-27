package org.DesignPattern;

import org.DesignPattern.entities.Transaction;

import java.util.List;

public interface TransactionListStrategy {
    List<Transaction> getTrasnactions(String userId);
}
