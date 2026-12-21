package com.ptuddd.cowallet.transaction.data;

import com.google.gson.annotations.SerializedName;

public class M2Category {
    public String id;
    @SerializedName("user_id")
    public String userId;
    public String name;
    public String type;
    public String color;
    public String icon;
    @SerializedName("is_default")
    public boolean isDefault;

    @Override
    public String toString() {
        return name != null ? name : "";
    }
}
