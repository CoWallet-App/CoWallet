package com.ptuddd.cowallet.core.model;

import com.google.gson.annotations.SerializedName;

/**
 * Bảng transactions — Giao dịch Thu/Chi cá nhân (M2 sở hữu ghi; M3 đồng bộ qua RPC; M4 đọc).
 */
public class Transaction {
    @SerializedName("id")
    public String id;

    @SerializedName("user_id")
    public String userId;

    @SerializedName("wallet_id")
    public String walletId;

    @SerializedName("category_id")
    public String categoryId;

    /** INCOME | EXPENSE | TRANSFER */
    @SerializedName("type")
    public String type;

    @SerializedName("amount")
    public long amount;

    @SerializedName("note")
    public String note;

    @SerializedName("transaction_date")
    public String transactionDate;

    /** Liên kết nếu giao dịch này được đồng bộ từ chi tiêu nhóm (M3) */
    @SerializedName("source_group_expense_id")
    public String sourceGroupExpenseId;

    @SerializedName("created_at")
    public String createdAt;
}
