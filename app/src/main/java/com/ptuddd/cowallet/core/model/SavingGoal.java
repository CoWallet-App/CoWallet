package com.ptuddd.cowallet.core.model;

import com.google.gson.annotations.SerializedName;

/**
 * Bảng saving_goals — Mục tiêu tiết kiệm (M1 sở hữu ghi; M2, M4 chỉ đọc).
 */
public class SavingGoal {
    @SerializedName("id")
    public String id;

    @SerializedName("user_id")
    public String userId;

    @SerializedName("name")
    public String name;

    @SerializedName("target_amount")
    public long targetAmount;

    @SerializedName("current_amount")
    public long currentAmount;

    @SerializedName("deadline")
    public String deadline;

    @SerializedName("created_at")
    public String createdAt;

    public int getProgressPercent() {
        if (targetAmount <= 0) {
            return 0;
        }
        return (int) Math.min(100, (currentAmount * 100L) / targetAmount);
    }
}
