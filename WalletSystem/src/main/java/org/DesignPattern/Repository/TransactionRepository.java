package org.DesignPattern.Repository;

import org.DesignPattern.entities.Transaction;
import org.DesignPattern.entities.TransactionType;
import org.DesignPattern.entities.User;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class TransactionRepository {
    private Map<String, List<Transaction>> trasnactions  =new ConcurrentHashMap<>();

    private static final TransactionRepository repository = new TransactionRepository();

    public static TransactionRepository getInstance() {
        return repository;
    }

    private TransactionRepository(){}
    public void save(Transaction transaction){
        trasnactions.putIfAbsent(transaction.getUser().getId(), new ArrayList<>());
        trasnactions.get(transaction.getUser().getId()).add(transaction);
    }
    public List<Transaction> getTransaction(String id){
        return trasnactions.getOrDefault(id, new ArrayList<>());
    }


}
