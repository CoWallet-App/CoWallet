package com.ptuddd.cowallet.core.model;

import com.google.gson.annotations.SerializedName;

/**
 * Bảng wallets (M1 sở hữu ghi; M2, M4 chỉ đọc).
 */
public class Wallet {
    @SerializedName("id")
    public String id;

    @SerializedName("user_id")
    public String userId;

    @SerializedName("name")
    public String name;

    /** CASH | BANK | EWALLET */
    @SerializedName("type")
    public String type;

    @SerializedName("balance")
    public long balance;

    @SerializedName("icon")
    public String icon;

    @SerializedName("color_hex")
    public String colorHex;

    @SerializedName("created_at")
    public String createdAt;
}
