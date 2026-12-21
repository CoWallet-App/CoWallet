
package com.ptuddd.cowallet.analytics.personal_chart;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;

import com.ptuddd.cowallet.analytics.AnalyticsApi;
import com.ptuddd.cowallet.analytics.BudgetApi;
import com.ptuddd.cowallet.analytics.ReminderApi;
import com.ptuddd.cowallet.core.model.Budget;
import com.ptuddd.cowallet.core.model.Category;
import com.ptuddd.cowallet.core.model.GroupExpense;
import com.ptuddd.cowallet.core.model.GroupMember;
import com.ptuddd.cowallet.core.model.Profile;
import com.ptuddd.cowallet.core.model.Transaction;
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

    private static final String TAG = "M4_DEBUG";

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

    private String getUserId() {
        return sessionManager.getUserId();
    }

    private boolean checkLogin(ResultCallback<?> callback) {
        String userId = getUserId();

        if (userId == null || userId.trim().isEmpty()) {
            callback.onError("Bạn chưa đăng nhập.");
            Log.e(TAG, "Không tìm thấy user_id trong SessionManager");
            return false;
        }

        return true;
    }

    // ==================== GIAO DỊCH CÁ NHÂN ====================

    public void getTransactionsByRange(
            String fromIso,
            String toIso,
            ResultCallback<List<Transaction>> callback
    ) {
        if (!checkLogin(callback)) return;

        String userId = getUserId();

        String dateFilter =
                "(transaction_date.gte." + fromIso
                        + ",transaction_date.lte." + toIso + ")";

        Log.d(TAG, "Lấy giao dịch cá nhân");
        Log.d(TAG, "user_id = " + userId);
        Log.d(TAG, "from = " + fromIso);
        Log.d(TAG, "to = " + toIso);

        Call<List<Transaction>> call =
                analyticsApi.getTransactionsInRange(
                        "eq." + userId,
                        dateFilter,
                        "transaction_date.asc"
                );

        execute(call, callback);
    }

    // ==================== GIAO DỊCH NHÓM ====================

    public void getGroupExpensesByRange(
            String fromIso,
            String toIso,
            ResultCallback<List<GroupExpense>> callback
    ) {
        if (!checkLogin(callback)) return;

        String userId = getUserId();

        Log.d(TAG, "Bắt đầu lấy danh sách nhóm của user: " + userId);

        Call<List<GroupMember>> memberCall =
                analyticsApi.getMyGroupMembers("eq." + userId);

        execute(memberCall, new ResultCallback<List<GroupMember>>() {
            @Override
            public void onSuccess(List<GroupMember> members) {

                if (members == null || members.isEmpty()) {
                    Log.w(TAG, "User chưa tham gia nhóm nào.");
                    callback.onSuccess(new ArrayList<>());
                    return;
                }

                Set<String> groupIds = new LinkedHashSet<>();

                for (GroupMember member : members) {
                    if (member != null
                            && member.groupId != null
                            && !member.groupId.trim().isEmpty()) {
                        groupIds.add(member.groupId);
                    }
                }

                if (groupIds.isEmpty()) {
                    callback.onSuccess(new ArrayList<>());
                    return;
                }

                StringBuilder groupFilter = new StringBuilder("in.(");

                int index = 0;

                for (String groupId : groupIds) {
                    if (index > 0) {
                        groupFilter.append(",");
                    }

                    groupFilter.append(groupId);
                    index++;
                }

                groupFilter.append(")");

                String dateFilter =
                        "(expense_date.gte." + fromIso
                                + ",expense_date.lte." + toIso + ")";

                Log.d(TAG, "Số nhóm tìm thấy: " + groupIds.size());
                Log.d(TAG, "Group filter: " + groupFilter);
                Log.d(TAG, "Date filter: " + dateFilter);

                Call<List<GroupExpense>> expenseCall =
                        analyticsApi.getGroupExpensesForStatsInRange(
                                groupFilter.toString(),
                                dateFilter,
                                "expense_date.asc"
                        );

                execute(expenseCall, callback);
            }

            @Override
            public void onError(String error) {
                Log.e(TAG, "Lỗi lấy thành viên nhóm: " + error);
                callback.onError(error);
            }
        });
    }

    // ==================== LẤY TÊN THÀNH VIÊN ====================

    public void getProfilesByIds(
            List<GroupExpense> expenses,
            ResultCallback<List<Profile>> callback
    ) {
        if (!checkLogin(callback)) return;

        Set<String> userIds = new LinkedHashSet<>();

        if (expenses != null) {
            for (GroupExpense expense : expenses) {
                if (expense != null
                        && expense.paidBy != null
                        && !expense.paidBy.trim().isEmpty()) {
                    userIds.add(expense.paidBy);
                }
            }
        }

        if (userIds.isEmpty()) {
            callback.onSuccess(new ArrayList<>());
            return;
        }

        StringBuilder filter = new StringBuilder("in.(");

        int index = 0;

        for (String userId : userIds) {
            if (index > 0) {
                filter.append(",");
            }

            filter.append(userId);
            index++;
        }

        filter.append(")");

        Log.d(TAG, "Lấy hồ sơ thành viên: " + filter);

        execute(
                analyticsApi.getProfilesByIds(
                        filter.toString(),
                        "id,full_name"
                ),
                callback
        );
    }

    // ==================== DANH MỤC ====================

    public void getCategories(
            ResultCallback<List<Category>> callback
    ) {
        execute(categoryReadApi.getCategories(), callback);
    }

    // ==================== NGÂN SÁCH ====================

    public void getBudgets(
            ResultCallback<List<Budget>> callback
    ) {
        if (!checkLogin(callback)) return;

        execute(
                budgetApi.getBudgets(
                        "eq." + getUserId(),
                        null,
                        null
                ),
                callback
        );
    }

    public void createBudget(
            Map<String, Object> body,
            ResultCallback<List<Budget>> callback
    ) {
        if (!checkLogin(callback)) return;

        if (body == null || body.isEmpty()) {
            callback.onError("Dữ liệu ngân sách không hợp lệ.");
            return;
        }

        Map<String, Object> requestBody = new HashMap<>(body);
        requestBody.put("user_id", getUserId());

        execute(budgetApi.createBudget(requestBody), callback);
    }

    public void updateBudget(
            String budgetId,
            Map<String, Object> body,
            ResultCallback<List<Budget>> callback
    ) {
        if (!checkLogin(callback)) return;

        if (budgetId == null || budgetId.trim().isEmpty()) {
            callback.onError("ID ngân sách không hợp lệ.");
            return;
        }

        if (body == null || body.isEmpty()) {
            callback.onError("Không có dữ liệu cập nhật.");
            return;
        }

        execute(
                budgetApi.updateBudget(
                        "eq." + budgetId,
                        "eq." + getUserId(),
                        body
                ),
                callback
        );
    }

    public void deleteBudget(
            String budgetId,
            ResultCallback<Void> callback
    ) {
        if (!checkLogin(callback)) return;

        if (budgetId == null || budgetId.trim().isEmpty()) {
            callback.onError("ID ngân sách không hợp lệ.");
            return;
        }

        execute(
                budgetApi.deleteBudget(
                        "eq." + budgetId,
                        "eq." + getUserId()
                ),
                callback
        );
    }

    // ==================== NHẮC NHỞ ====================

    public void getReminders(
            ResultCallback<List<AnalyticsReminder>> callback
    ) {
        if (!checkLogin(callback)) return;

        execute(
                reminderApi.getReminders(
                        "eq." + getUserId(),
                        "remind_at.asc"
                ),
                callback
        );
    }

    public void createReminder(
            String title,
            String message,
            String remindAt,
            ResultCallback<List<AnalyticsReminder>> callback
    ) {
        if (!checkLogin(callback)) return;

        if (title == null || title.trim().isEmpty()) {
            callback.onError("Vui lòng nhập tiêu đề nhắc nhở.");
            return;
        }

        if (remindAt == null || remindAt.trim().isEmpty()) {
            callback.onError("Vui lòng chọn thời gian nhắc nhở.");
            return;
        }

        Map<String, Object> body = new HashMap<>();

        body.put("user_id", getUserId());
        body.put("title", title.trim());
        body.put("message", message == null ? "" : message.trim());
        body.put("remind_at", remindAt);
        body.put("is_enabled", true);

        execute(reminderApi.createReminder(body), callback);
    }

    public void deleteReminder(
            String reminderId,
            ResultCallback<Void> callback
    ) {
        if (!checkLogin(callback)) return;

        if (reminderId == null || reminderId.trim().isEmpty()) {
            callback.onError("ID nhắc nhở không hợp lệ.");
            return;
        }

        execute(
                reminderApi.deleteReminder(
                        "eq." + reminderId,
                        "eq." + getUserId()
                ),
                callback
        );
    }

    // ==================== XỬ LÝ CALLBACK ====================

    private <T> void execute(
            Call<T> call,
            ResultCallback<T> callback
    ) {
        Log.d(TAG, "REQUEST: " + call.request().url());

        call.enqueue(new Callback<T>() {
            @Override
            public void onResponse(
                    @NonNull Call<T> call,
                    @NonNull Response<T> response
            ) {
                Log.d(TAG, "HTTP CODE: " + response.code());

                if (response.isSuccessful()) {
                    T body = response.body();

                    Log.d(
                            TAG,
                            "RESPONSE: "
                                    + (body == null ? "NULL" : body.toString())
                    );

                    callback.onSuccess(body);

                } else {
                    String errorBody = "";

                    try {
                        if (response.errorBody() != null) {
                            errorBody = response.errorBody().string();
                        }
                    } catch (Exception e) {
                        errorBody = e.getMessage();
                    }

                    Log.e(
                            TAG,
                            "HTTP ERROR " + response.code() + ": " + errorBody
                    );

                    callback.onError(
                            "HTTP " + response.code() + ": " + errorBody
                    );
                }
            }

            @Override
            public void onFailure(
                    @NonNull Call<T> call,
                    @NonNull Throwable t
            ) {
                Log.e(TAG, "API FAILURE: " + t.getMessage(), t);
                callback.onError(getErrorMessage(t));
            }
        });
    }

    private String getErrorMessage(Throwable t) {
        if (t.getMessage() != null && !t.getMessage().isEmpty()) {
            return t.getMessage();
        }

        return "Đã xảy ra lỗi kết nối.";
    }

    // ==================== API ĐỌC DANH MỤC ====================

    private interface CategoryReadApi {

        @GET("rest/v1/categories")
        Call<List<Category>> getCategories();
    }
}
