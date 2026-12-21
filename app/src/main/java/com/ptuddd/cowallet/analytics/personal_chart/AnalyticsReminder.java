
package com.ptuddd.cowallet.analytics.personal_chart;

import com.google.gson.annotations.SerializedName;

public class AnalyticsReminder {

    @SerializedName("id")
    public String id;

    @SerializedName("user_id")
    public String userId;

    @SerializedName("title")
    public String title;

    @SerializedName("message")
    public String message;

    @SerializedName("remind_at")
    public String remindAt;

    @SerializedName("is_enabled")
    public boolean isEnabled;

    @SerializedName("created_at")
    public String createdAt;

    public AnalyticsReminder() {
    }
}
