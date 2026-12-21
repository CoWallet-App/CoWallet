package com.ptuddd.cowallet.core.model;

import com.google.gson.annotations.SerializedName;

public class Profile {

    @SerializedName("id")
    public String id;

    @SerializedName("full_name")
    public String fullName;
}