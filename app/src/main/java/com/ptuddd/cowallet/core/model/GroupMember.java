package com.ptuddd.cowallet.core.model;

import com.google.gson.annotations.SerializedName;

/**
 * Bảng group_members — Thành viên trong nhóm (M3 sở hữu ghi).
 */
public class GroupMember {
    @SerializedName("id")
    public String id;

    @SerializedName("group_id")
    public String groupId;

    @SerializedName("user_id")
    public String userId;

    /** ADMIN | MEMBER */
    @SerializedName("role")
    public String role;

    @SerializedName("joined_at")
    public String joinedAt;
}
