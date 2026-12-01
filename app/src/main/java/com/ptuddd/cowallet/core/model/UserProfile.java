package com.ptuddd.cowallet.core.model;

import com.google.gson.annotations.SerializedName;

/**
 * Bảng profiles (M1 sở hữu ghi; M2, M3, M4 chỉ đọc).
 */
public class UserProfile {
    @SerializedName("id")
    public String id;

    @SerializedName("email")
    public String email;

    @SerializedName("full_name")
    public String fullName;

    @SerializedName("avatar_url")
    public String avatarUrl;

    @SerializedName("phone")
    public String phone;

    @SerializedName("bank_name")
    public String bankName;

    @SerializedName("bank_account_no")
    public String bankAccountNo;

    @SerializedName("created_at")
    public String createdAt;
}
