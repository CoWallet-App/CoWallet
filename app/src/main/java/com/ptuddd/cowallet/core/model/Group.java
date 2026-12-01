package com.ptuddd.cowallet.core.model;

import com.google.gson.annotations.SerializedName;

/**
 * Bảng groups — Nhóm quỹ chung (M3 sở hữu ghi; M2, M4 chỉ đọc).
 */
public class Group {
    @SerializedName("id")
    public String id;

    @SerializedName("name")
    public String name;

    @SerializedName("description")
    public String description;

    @SerializedName("invite_code")
    public String inviteCode;

    @SerializedName("created_by")
    public String createdBy;

    @SerializedName("created_at")
    public String createdAt;
}
