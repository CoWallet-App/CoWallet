package com.ptuddd.cowallet.core.model;

import com.google.gson.annotations.SerializedName;

/**
 * Bảng group_expense_splits — Chi tiết phần tiền mỗi thành viên phải trả trong 1 khoản chi nhóm.
 */
public class GroupExpenseSplit {
    @SerializedName("id")
    public String id;

    @SerializedName("expense_id")
    public String expenseId;

    @SerializedName("user_id")
    public String userId;

    @SerializedName("owed_amount")
    public long owedAmount;

    @SerializedName("percent")
    public double percent;
}
