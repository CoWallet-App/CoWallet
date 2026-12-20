package com.ptuddd.cowallet.transaction.data;

public class M2Wallet {
    public String id;
    public String name;
    public double balance;

    @Override
    public String toString() {
        return (name != null ? name : "Ví") + " (" + M2FormatUtils.formatVnd(balance) + ")";
    }
}
