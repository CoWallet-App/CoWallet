package com.ptuddd.cowallet.auth.register;

import com.google.gson.annotations.SerializedName;
import com.ptuddd.cowallet.core.model.AuthResponse;

import java.util.List;

public class SignUpResponse extends AuthResponse {

    @SerializedName("identities")
    public List<Object> rootIdentities;

    public boolean isDuplicateUnconfirmedSignup() {
        if (user != null && user.isDuplicateUnconfirmedSignup()) {
            return true;
        }
        return rootIdentities != null && rootIdentities.isEmpty();
    }
}
