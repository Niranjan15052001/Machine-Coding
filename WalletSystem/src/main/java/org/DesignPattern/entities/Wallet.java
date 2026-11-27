package org.DesignPattern.entities;

import java.math.BigDecimal;

public class Wallet {
    private volatile BigDecimal balence;


    public Wallet(){
        balence = new BigDecimal(0);
    }
    public synchronized BigDecimal getBalence(){
        return balence;
    }
    public synchronized BigDecimal addAmount(BigDecimal amount){
        balence = balence.add(amount);
        return  balence;
    }
    public synchronized BigDecimal debit(BigDecimal amount){
        if(balence.compareTo(amount)<0){
            throw new UnsupportedOperationException("Insuffieicent balence");
        }
        balence = balence.subtract(amount);
        return balence;
    }
}
