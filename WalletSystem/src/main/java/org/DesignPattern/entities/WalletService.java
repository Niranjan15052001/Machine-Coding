package org.DesignPattern.entities;

import org.DesignPattern.Repository.TransactionRepository;
import org.DesignPattern.Repository.UserRepository;
import org.DesignPattern.TransactionListStrategy;

import java.math.BigDecimal;
import java.util.List;

public class WalletService {
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;

    public WalletService() {
        this.userRepository = UserRepository.getUserRepository();
        this.transactionRepository = TransactionRepository.getInstance();
    }
    public User createUser(String id, String name){
        User user = new User(id, name, new Wallet());
        userRepository.save(user);
        return user;
    }
    public void addMoney(String userId, BigDecimal amount){
        User user = userRepository.getUserById(userId);
        if(user == null){
            throw new RuntimeException("Invalid user");
        }
        if(amount.compareTo(BigDecimal.valueOf(0))<=0){
            throw new RuntimeException("invalid amout");
        }
        Transaction trasction = new Transaction(user,TransactionType.CREDIT, amount);
        trasction.setStatus(TrasnactionStatus.CREATED);
        Wallet wallet = user.getWallet();
        wallet.addAmount(amount);
        trasction.setStatus(TrasnactionStatus.SUCCESS);
        transactionRepository.save(trasction);
    }
    public void transfer(String from, String to, BigDecimal amount){
        User userfrom = userRepository.getUserById(from);
        User userTo = userRepository.getUserById(to);
        if(userfrom==null || userTo==null || userfrom.equals(userTo)){
            throw new RuntimeException("User not found");
        }
        if(amount.compareTo(new BigDecimal(0))<=0){
            throw new RuntimeException("amount cannot be in negative");
        }
        Transaction trasctionFrom = new Transaction(userfrom,TransactionType.DEBIT, amount);
        trasctionFrom.setStatus(TrasnactionStatus.CREATED);
        Wallet walletFrom = userfrom.getWallet();
        Transaction trasctionTo = new Transaction(userTo,TransactionType.CREDIT, amount);
        trasctionTo.setStatus(TrasnactionStatus.CREATED);
        Wallet walletTo = userTo.getWallet();
        Wallet first  = from.compareTo(to) < 0 ? walletFrom : walletTo;
        Wallet second = (first == walletFrom) ? walletTo : walletFrom;
        synchronized (first) {
            synchronized (second) {
                walletFrom.debit(amount);
                trasctionFrom.setStatus(TrasnactionStatus.SUCCESS);
                transactionRepository.save(trasctionFrom);
            }
            walletTo.addAmount(amount);
            trasctionTo.setStatus(TrasnactionStatus.SUCCESS);
            transactionRepository.save(trasctionTo);
        }

    }
    public List<Transaction> getTrasactions(String userId){
        return transactionRepository.getTransaction(userId);
    }

    private void validation(User from, User to, BigDecimal amount){
        if(from==null || to== null || from.equals(to)){
            throw new RuntimeException("Invalid User");
        }
    }
    public BigDecimal getBalance(String userID){
        User user = userRepository.getUserById(userID);
        if(user == null){
            throw new RuntimeException("Invalid userId");
        }
        return user.getWallet().getBalence();
    }

    public List<Transaction> getTransaction(String userId, TransactionType type){
        TransactionListStrategy t = new ListTrasactionByType(type);
        return t.getTrasnactions(userId);
    }
}
