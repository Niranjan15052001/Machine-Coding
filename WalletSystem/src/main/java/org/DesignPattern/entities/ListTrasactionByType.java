package org.DesignPattern.entities;

import org.DesignPattern.Repository.TransactionRepository;
import org.DesignPattern.Repository.UserRepository;
import org.DesignPattern.TransactionListStrategy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ListTrasactionByType implements TransactionListStrategy {

    private final TransactionType type;
    private final UserRepository repository;
    private final TransactionRepository transactionRepository = TransactionRepository.getInstance();

    public ListTrasactionByType(TransactionType type) {
        this.type = type;
        repository = UserRepository.getUserRepository();
    }

    @Override
    public List<Transaction> getTrasnactions(String userId) {
        List<Transaction> transactions= transactionRepository.getTransaction(userId);
        if(transactions == null){
            return new ArrayList<>();
        }
        List<Transaction> t = transactions.stream()
                .filter(k-> k.getType().equals(type))
                .sorted(Comparator.comparing(Transaction::getAmount))
                .toList();
        return t;

    }
}
