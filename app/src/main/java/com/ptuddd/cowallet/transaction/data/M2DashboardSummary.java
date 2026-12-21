package com.ptuddd.cowallet.transaction.data;

import com.google.gson.annotations.SerializedName;

public class M2DashboardSummary {
    @SerializedName("total_balance")
    public double totalBalance;
    @SerializedName("month_income")
    public double monthIncome;
    @SerializedName("month_expense")
    public double monthExpense;
    @SerializedName("group_owed_to_me")
    public double groupOwedToMe;
    @SerializedName("group_i_owe")
    public double groupIOwe;
    @SerializedName("group_net")
    public double groupNet;
}
