package com.ptuddd.cowallet.core.model;

import com.google.gson.annotations.SerializedName;

/**
 * Bảng budgets — Ngân sách theo danh mục/tháng (M2 sở hữu ghi; M4 đọc để cảnh báo).
 */
public class Budget {
    @SerializedName("id")
    public String id;

    @SerializedName("user_id")
    public String userId;

    @SerializedName("category_id")
    public String categoryId;

    /** Định dạng YYYY-MM, ví dụ: 2026-12 */
    @SerializedName("month_key")
    public String monthKey;

    @SerializedName("limit_amount")
    public long limitAmount;

    @SerializedName("created_at")
    public String createdAt;
}
