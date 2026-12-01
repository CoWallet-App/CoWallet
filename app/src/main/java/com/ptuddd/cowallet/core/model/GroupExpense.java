package com.ptuddd.cowallet.core.model;

import com.google.gson.annotations.SerializedName;

/**
 * Bảng group_expenses — Khoản chi chung đồng bộ Realtime (M3 sở hữu ghi; M4 đọc thống kê).
 */
public class GroupExpense {
    @SerializedName("id")
    public String id;

    @SerializedName("group_id")
    public String groupId;

    @SerializedName("paid_by")
    public String paidBy;

    @SerializedName("title")
    public String title;

    @SerializedName("total_amount")
    public long totalAmount;

    /** EQUAL | EXACT | PERCENT */
    @SerializedName("split_type")
    public String splitType;

    @SerializedName("expense_date")
    public String expenseDate;

    @SerializedName("note")
    public String note;

    @SerializedName("created_at")
    public String createdAt;
}
