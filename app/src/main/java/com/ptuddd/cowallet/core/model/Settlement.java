package com.ptuddd.cowallet.core.model;

import com.google.gson.annotations.SerializedName;

/**
 * Bảng settlements — Lịch sử thanh toán / gạch nợ trong nhóm (M3 sở hữu ghi).
 */
public class Settlement {
    @SerializedName("id")
    public String id;

    @SerializedName("group_id")
    public String groupId;

    @SerializedName("from_user_id")
    public String fromUserId;

    @SerializedName("to_user_id")
    public String toUserId;

    @SerializedName("amount")
    public long amount;

    @SerializedName("note")
    public String note;

    @SerializedName("settled_at")
    public String settledAt;
}
