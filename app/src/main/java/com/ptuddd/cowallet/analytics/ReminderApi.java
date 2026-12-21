
package com.ptuddd.cowallet.analytics;

import com.ptuddd.cowallet.analytics.personal_chart.AnalyticsReminder;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Headers;
import retrofit2.http.POST;
import retrofit2.http.Query;

public interface ReminderApi {

    // Lấy danh sách nhắc nhở của người dùng
    @GET("rest/v1/reminders")
    Call<List<AnalyticsReminder>> getReminders(
            @Query("user_id") String userIdFilter,
            @Query("order") String order
    );

    // Thêm nhắc nhở
    @POST("rest/v1/reminders")
    @Headers("Prefer: return=representation")
    Call<List<AnalyticsReminder>> createReminder(
            @Body Map<String, Object> body
    );

    // Xóa nhắc nhở
    @DELETE("rest/v1/reminders")
    Call<Void> deleteReminder(
            @Query("id") String idFilter,
            @Query("user_id") String userIdFilter
    );
}
