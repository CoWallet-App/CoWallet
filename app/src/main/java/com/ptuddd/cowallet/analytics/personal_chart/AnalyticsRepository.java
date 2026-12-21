package com.ptuddd.cowallet.analytics.personal_chart;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;

import com.ptuddd.cowallet.analytics.AnalyticsApi;
import com.ptuddd.cowallet.analytics.BudgetApi;
import com.ptuddd.cowallet.analytics.ReminderApi;
import com.ptuddd.cowallet.core.model.Budget;
import com.ptuddd.cowallet.core.model.Category;
import com.ptuddd.cowallet.core.model.Group;
import com.ptuddd.cowallet.core.model.GroupExpense;
import com.ptuddd.cowallet.core.model.GroupMember;
import com.ptuddd.cowallet.core.model.Transaction;
import com.ptuddd.cowallet.core.model.UserProfile;
import com.ptuddd.cowallet.core.network.ApiClient;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.core.session.SessionManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.http.GET;

public class AnalyticsRepository {

    private static final String TAG = "M4_ANALYTICS";

    private final AnalyticsApi analyticsApi;
    private final BudgetApi budgetApi;
    private final ReminderApi reminderApi;
    private final CategoryReadApi categoryReadApi;
    private final SessionManager sessionManager;

    public AnalyticsRepository(Context context) {
        Retrofit retrofit = ApiClient.getRetrofit(context);
        analyticsApi = retrofit.create(AnalyticsApi.class);
        budgetApi = retrofit.create(BudgetApi.class);
        reminderApi = retrofit.create(ReminderApi.class);
        categoryReadApi = retrofit.create(CategoryReadApi.class);
        sessionManager = SessionManager.getInstance(context);
    }

    public String getUserId() {
        return sessionManager.getUserId();
    }

    private boolean checkLogin(ResultCallback<?> callback) {
        String userId = getUserId();
        if (userId == null || userId.trim().isEmpty()) {
            callback.onError("Bạn chưa đăng nhập.");
            return false;
        }
        return true;
    }

    public void getTransactionsByRange(String fromIso, String toIso, ResultCallback<List<Transaction>> callback) {
        if (!checkLogin(callback)) return;
        String dateFilter = "(transaction_date.gte." + fromIso + ",transaction_date.lte." + toIso + ")";
        execute(analyticsApi.getTransactionsInRange("eq." + getUserId(), dateFilter, "transaction_date.asc"), callback);
    }

    public void getMyGroups(ResultCallback<List<Group>> callback) {
        if (!checkLogin(callback)) return;
        execute(analyticsApi.getMyGroupMembers("eq." + getUserId()), new ResultCallback<List<GroupMember>>() {
            @Override
            public void onSuccess(List<GroupMember> members) {
                if (members == null || members.isEmpty()) {
                    callback.onSuccess(new ArrayList<>());
                    return;
                }
                Set<String> groupIds = new LinkedHashSet<>();
                for (GroupMember m : members) {
                    if (m != null && m.groupId != null && !m.groupId.trim().isEmpty()) {
                        groupIds.add(m.groupId);
                    }
                }
                if (groupIds.isEmpty()) {
                    callback.onSuccess(new ArrayList<>());
                    return;
                }
                execute(analyticsApi.getGroupsByIds(buildInFilter(groupIds), "created_at.desc"), callback);
            }

            @Override
            public void onError(String error) {
                callback.onError(error);
            }
        });
    }

    public void getGroupExpensesByRange(String groupIdOrNull, String fromIso, String toIso, ResultCallback<List<GroupExpense>> callback) {
        if (!checkLogin(callback)) return;
        String dateFilter = "(expense_date.gte." + fromIso + ",expense_date.lte." + toIso + ")";

        if (groupIdOrNull != null && !groupIdOrNull.trim().isEmpty()) {
            execute(analyticsApi.getGroupExpensesForStatsInRange("eq." + groupIdOrNull, dateFilter, "expense_date.desc"), callback);
            return;
        }

        execute(analyticsApi.getMyGroupMembers("eq." + getUserId()), new ResultCallback<List<GroupMember>>() {
            @Override
            public void onSuccess(List<GroupMember> members) {
                if (members == null || members.isEmpty()) {
                    callback.onSuccess(new ArrayList<>());
                    return;
                }
                Set<String> groupIds = new LinkedHashSet<>();
                for (GroupMember m : members) {
                    if (m != null && m.groupId != null && !m.groupId.trim().isEmpty()) {
                        groupIds.add(m.groupId);
                    }
                }
                if (groupIds.isEmpty()) {
                    callback.onSuccess(new ArrayList<>());
                    return;
                }
                execute(analyticsApi.getGroupExpensesForStatsInRange(buildInFilter(groupIds), dateFilter, "expense_date.desc"), callback);
            }

            @Override
            public void onError(String error) {
                callback.onError(error);
            }
        });
    }

    public void getProfilesByIds(List<GroupExpense> expenses, ResultCallback<List<UserProfile>> callback) {
        if (!checkLogin(callback)) return;
        Set<String> userIds = new LinkedHashSet<>();
        if (expenses != null) {
            for (GroupExpense e : expenses) {
                if (e != null && e.paidBy != null && !e.paidBy.trim().isEmpty()) {
                    userIds.add(e.paidBy);
                }
            }
        }
        if (userIds.isEmpty()) {
            callback.onSuccess(new ArrayList<>());
            return;
        }
        execute(analyticsApi.getProfilesByIds(buildInFilter(userIds), "id,full_name,email"), callback);
    }

    public void getCategories(ResultCallback<List<Category>> callback) {
        execute(categoryReadApi.getCategories(), callback);
    }

    public void getBudgets(String monthKey, ResultCallback<List<Budget>> callback) {
        if (!checkLogin(callback)) return;
        String monthFilter = monthKey != null && !monthKey.trim().isEmpty() ? "eq." + monthKey : null;
        execute(budgetApi.getBudgets("eq." + getUserId(), monthFilter, "created_at.asc"), callback);
    }

    public void createBudget(Map<String, Object> body, ResultCallback<List<Budget>> callback) {
        if (!checkLogin(callback)) return;
        Map<String, Object> requestBody = new HashMap<>(body);
        requestBody.put("user_id", getUserId());
        execute(budgetApi.createBudget(requestBody), callback);
    }

    public void updateBudget(String budgetId, Map<String, Object> body, ResultCallback<List<Budget>> callback) {
        if (!checkLogin(callback)) return;
        execute(budgetApi.updateBudget("eq." + budgetId, "eq." + getUserId(), body), callback);
    }

    public void deleteBudget(String budgetId, ResultCallback<Void> callback) {
        if (!checkLogin(callback)) return;
        execute(budgetApi.deleteBudget("eq." + budgetId, "eq." + getUserId()), callback);
    }

    public void getReminders(ResultCallback<List<AnalyticsReminder>> callback) {
        if (!checkLogin(callback)) return;
        execute(reminderApi.getReminders("eq." + getUserId(), "remind_at.asc"), callback);
    }

    public void createReminder(String title, String message, String remindAt, ResultCallback<List<AnalyticsReminder>> callback) {
        if (!checkLogin(callback)) return;
        Map<String, Object> body = new HashMap<>();
        body.put("user_id", getUserId());
        body.put("title", title.trim());
        body.put("message", message == null ? "" : message.trim());
        body.put("remind_at", remindAt);
        body.put("is_enabled", true);
        execute(reminderApi.createReminder(body), callback);
    }

    public void updateReminderEnabled(String reminderId, boolean enabled, ResultCallback<List<AnalyticsReminder>> callback) {
        if (!checkLogin(callback)) return;
        Map<String, Object> body = new HashMap<>();
        body.put("is_enabled", enabled);
        execute(reminderApi.updateReminder("eq." + reminderId, "eq." + getUserId(), body), callback);
    }

    public void deleteReminder(String reminderId, ResultCallback<Void> callback) {
        if (!checkLogin(callback)) return;
        execute(reminderApi.deleteReminder("eq." + reminderId, "eq." + getUserId()), callback);
    }

    private String buildInFilter(Set<String> ids) {
        StringBuilder sb = new StringBuilder("in.(");
        int i = 0;
        for (String id : ids) {
            if (i++ > 0) sb.append(",");
            sb.append(id);
        }
        sb.append(")");
        return sb.toString();
    }

    private <T> void execute(Call<T> call, ResultCallback<T> callback) {
        call.enqueue(new Callback<T>() {
            @Override
            public void onResponse(@NonNull Call<T> call, @NonNull Response<T> response) {
                if (response.isSuccessful()) {
                    callback.onSuccess(response.body());
                } else {
                    String errorBody = "";
                    try {
                        if (response.errorBody() != null) {
                            errorBody = response.errorBody().string();
                        }
                    } catch (Exception e) {
                        errorBody = e.getMessage();
                    }
                    Log.e(TAG, "HTTP " + response.code() + ": " + errorBody);
                    if (response.code() == 409) {
                        callback.onError("Dữ liệu đã tồn tại cho tháng này.");
                    } else {
                        callback.onError("HTTP " + response.code());
                    }
                }
            }

            @Override
            public void onFailure(@NonNull Call<T> call, @NonNull Throwable t) {
                Log.e(TAG, "API FAILURE: " + t.getMessage(), t);
                callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng.");
            }
        });
    }

    private interface CategoryReadApi {
        @GET("rest/v1/categories")
        Call<List<Category>> getCategories();
    }
}
