package com.ptuddd.cowallet.core.model;

import com.google.gson.annotations.SerializedName;

/**
 * Bảng categories — Danh mục thu/chi (M2 sở hữu ghi; M4 chỉ đọc).
 */
public class Category {
    @SerializedName("id")
    public String id;

    /** Null nếu là danh mục mặc định của hệ thống */
    @SerializedName("user_id")
    public String userId;

    @SerializedName("name")
    public String name;

    /** INCOME | EXPENSE */
    @SerializedName("type")
    public String type;

    @SerializedName("icon")
    public String icon;

    @SerializedName("color_hex")
    public String colorHex;

    @SerializedName("is_default")
    public boolean isDefault;
}
