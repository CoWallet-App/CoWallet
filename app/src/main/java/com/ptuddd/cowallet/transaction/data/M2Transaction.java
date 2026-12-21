package com.ptuddd.cowallet.transaction.data;

import com.google.gson.annotations.SerializedName;

public class M2Transaction {
    public String id;
    @SerializedName("user_id")
    public String userId;
    @SerializedName("wallet_id")
    public String walletId;
    @SerializedName("category_id")
    public String categoryId;
    public String type;
    public double amount;
    public String note;
    @SerializedName("transaction_date")
    public String transactionDate;
    @SerializedName("group_expense_id")
    public String groupExpenseId;
    @SerializedName("categories")
    public CategoryRef category;
    @SerializedName("wallets")
    public WalletRef wallet;

    public static class CategoryRef {
        public String name;
        public String color;
        public String icon;
    }

    public static class WalletRef {
        public String name;
    }

    public String getCategoryName() {
        if (category != null && category.name != null && !category.name.isEmpty()) {
            return category.name;
        }
        return "Không phân loại";
    }

    public String getCategoryColor() {
        if (category != null && category.color != null && !category.color.isEmpty()) {
            return category.color;
        }
        return "#2563EB";
    }

    public String getWalletName() {
        if (wallet != null && wallet.name != null && !wallet.name.isEmpty()) {
            return wallet.name;
        }
        return "Ví";
    }
}
