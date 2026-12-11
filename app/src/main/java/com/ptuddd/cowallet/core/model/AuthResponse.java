package com.ptuddd.cowallet.core.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;
import java.util.Map;

/**
 * Phản hồi từ Supabase Auth (/auth/v1/token, /auth/v1/signup hoặc /auth/v1/verify).
 */
public class AuthResponse {
    @SerializedName("access_token")
    public String accessToken;

    @SerializedName("refresh_token")
    public String refreshToken;

    @SerializedName("expires_in")
    public long expiresIn;

    @SerializedName("user")
    public AuthUser user;

    public static class AuthUser {
        @SerializedName("id")
        public String id;

        @SerializedName("email")
        public String email;

        @SerializedName("identities")
        public List<Object> identities;

        @SerializedName("user_metadata")
        public Map<String, Object> userMetadata;

        public boolean isDuplicateUnconfirmedSignup() {
            return identities != null && identities.isEmpty();
        }

        public String getMetadataFullName() {
            String fullName = readMetadataString("full_name");
            if (!fullName.isEmpty()) {
                return fullName;
            }
            return readMetadataString("name");
        }

        public String getMetadataAvatarUrl() {
            String avatar = readMetadataString("avatar_url");
            if (!avatar.isEmpty()) {
                return avatar;
            }
            return readMetadataString("picture");
        }

        private String readMetadataString(String key) {
            if (userMetadata == null) {
                return "";
            }
            Object val = userMetadata.get(key);
            return val != null ? val.toString().trim() : "";
        }
    }
}
