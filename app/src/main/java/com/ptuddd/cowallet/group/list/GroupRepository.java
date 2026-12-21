package com.ptuddd.cowallet.group.list;

import android.content.Context;

import com.ptuddd.cowallet.core.model.Group;
import com.ptuddd.cowallet.core.model.GroupExpense;
import com.ptuddd.cowallet.core.model.GroupExpenseSplit;
import com.ptuddd.cowallet.core.model.GroupMember;
import com.ptuddd.cowallet.core.model.Settlement;
import com.ptuddd.cowallet.core.model.UserProfile;
import com.ptuddd.cowallet.core.network.ApiClient;
import com.ptuddd.cowallet.group.GroupApi;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class GroupRepository {

    public interface RepoCallback<T> {
        void onSuccess(T data);
        void onError(String message);
    }

    private final GroupApi api;

    public GroupRepository(Context context) {
        this.api = ApiClient.getRetrofit(context).create(GroupApi.class);
    }

    public GroupApi getApi() {
        return api;
    }

    public void fetchGroups(RepoCallback<List<Group>> callback) {
        api.getGroups("created_at.desc").enqueue(new Callback<List<Group>>() {
            @Override
            public void onResponse(Call<List<Group>> call, Response<List<Group>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    callback.onSuccess(response.body());
                } else {
                    callback.onError("Không tải được danh sách nhóm (" + response.code() + ")");
                }
            }

            @Override
            public void onFailure(Call<List<Group>> call, Throwable t) {
                callback.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    public void createGroup(String name, String inviteCode, String userId, RepoCallback<Group> callback) {
        createGroup(name, "", inviteCode, userId, callback);
    }

    public void createGroup(String name, String description, String inviteCode, String userId, RepoCallback<Group> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("description", description != null ? description.trim() : "");
        body.put("invite_code", inviteCode);
        body.put("created_by", userId);

        api.createGroup("return=representation", body).enqueue(new Callback<List<Group>>() {
            @Override
            public void onResponse(Call<List<Group>> call, Response<List<Group>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    callback.onSuccess(response.body().get(0));
                } else {
                    callback.onError("Không thể tạo nhóm (" + response.code() + ")");
                }
            }

            @Override
            public void onFailure(Call<List<Group>> call, Throwable t) {
                callback.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    public void updateGroupName(String groupId, String newName, RepoCallback<Void> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", newName);
        api.updateGroup("eq." + groupId, body).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    callback.onSuccess(null);
                } else {
                    callback.onError("Không thể đổi tên nhóm (" + response.code() + ")");
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                callback.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    public void joinGroupByCode(String code, RepoCallback<Group> callback) {
        Map<String, Object> params = new HashMap<>();
        params.put("p_invite_code", code.trim().toUpperCase());
        api.joinGroupByCode(params).enqueue(new Callback<Group>() {
            @Override
            public void onResponse(Call<Group> call, Response<Group> response) {
                if (response.isSuccessful() && response.body() != null) {
                    callback.onSuccess(response.body());
                } else {
                    callback.onError("Không tìm thấy nhóm hoặc bạn không thể tham gia (" + response.code() + ")");
                }
            }

            @Override
            public void onFailure(Call<Group> call, Throwable t) {
                callback.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    public void fetchGroupExpenses(String groupId, RepoCallback<List<GroupExpense>> callback) {
        api.getGroupExpenses("eq." + groupId, "expense_date.desc").enqueue(new Callback<List<GroupExpense>>() {
            @Override
            public void onResponse(Call<List<GroupExpense>> call, Response<List<GroupExpense>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    callback.onSuccess(response.body());
                } else {
                    callback.onError("Không tải được khoản chi (" + response.code() + ")");
                }
            }

            @Override
            public void onFailure(Call<List<GroupExpense>> call, Throwable t) {
                callback.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    public void fetchGroupSplits(List<GroupExpense> expenses, RepoCallback<List<GroupExpenseSplit>> callback) {
        if (expenses == null || expenses.isEmpty()) {
            callback.onSuccess(Collections.emptyList());
            return;
        }
        StringBuilder sb = new StringBuilder("in.(");
        for (int i = 0; i < expenses.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(expenses.get(i).id);
        }
        sb.append(")");
        api.getGroupExpenseSplits(sb.toString()).enqueue(new Callback<List<GroupExpenseSplit>>() {
            @Override
            public void onResponse(Call<List<GroupExpenseSplit>> call, Response<List<GroupExpenseSplit>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    callback.onSuccess(response.body());
                } else {
                    callback.onError("Không tải được chi tiết chia tiền (" + response.code() + ")");
                }
            }

            @Override
            public void onFailure(Call<List<GroupExpenseSplit>> call, Throwable t) {
                callback.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    public void fetchGroupMembers(String groupId, RepoCallback<List<GroupMember>> callback) {
        api.getGroupMembers("eq." + groupId).enqueue(new Callback<List<GroupMember>>() {
            @Override
            public void onResponse(Call<List<GroupMember>> call, Response<List<GroupMember>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    callback.onSuccess(response.body());
                } else {
                    callback.onError("Không tải được thành viên (" + response.code() + ")");
                }
            }

            @Override
            public void onFailure(Call<List<GroupMember>> call, Throwable t) {
                callback.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    public void fetchProfilesMap(List<String> userIds, RepoCallback<Map<String, UserProfile>> callback) {
        Set<String> unique = new HashSet<>();
        if (userIds != null) {
            for (String id : userIds) {
                if (id != null && !id.isEmpty()) unique.add(id);
            }
        }
        if (unique.isEmpty()) {
            callback.onSuccess(Collections.emptyMap());
            return;
        }
        StringBuilder sb = new StringBuilder("in.(");
        int i = 0;
        for (String id : unique) {
            if (i++ > 0) sb.append(",");
            sb.append(id);
        }
        sb.append(")");
        api.getProfilesByIds(sb.toString()).enqueue(new Callback<List<UserProfile>>() {
            @Override
            public void onResponse(Call<List<UserProfile>> call, Response<List<UserProfile>> response) {
                Map<String, UserProfile> map = new HashMap<>();
                if (response.isSuccessful() && response.body() != null) {
                    for (UserProfile p : response.body()) {
                        map.put(p.id, p);
                    }
                }
                callback.onSuccess(map);
            }

            @Override
            public void onFailure(Call<List<UserProfile>> call, Throwable t) {
                callback.onSuccess(Collections.emptyMap());
            }
        });
    }

    public void fetchSettlements(String groupId, RepoCallback<List<Settlement>> callback) {
        api.getSettlements("eq." + groupId, "settled_at.desc").enqueue(new Callback<List<Settlement>>() {
            @Override
            public void onResponse(Call<List<Settlement>> call, Response<List<Settlement>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    callback.onSuccess(response.body());
                } else {
                    callback.onError("Không tải được lịch sử gạch nợ (" + response.code() + ")");
                }
            }

            @Override
            public void onFailure(Call<List<Settlement>> call, Throwable t) {
                callback.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    public void settleDebt(String groupId, String fromUserId, String toUserId, long amount, String note, RepoCallback<Void> callback) {
        Map<String, Object> params = new HashMap<>();
        params.put("p_group_id", groupId);
        params.put("p_from_user_id", fromUserId);
        params.put("p_to_user_id", toUserId);
        params.put("p_amount", amount);
        params.put("p_note", note);
        api.settleGroupDebt(params).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    callback.onSuccess(null);
                } else {
                    callback.onError("Gạch nợ thất bại (" + response.code() + ")");
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                callback.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    public static Map<String, Long> computeNetBalances(
            List<GroupMember> members,
            List<GroupExpense> expenses,
            List<GroupExpenseSplit> splits,
            List<Settlement> settlements) {
        Map<String, Long> net = new HashMap<>();
        if (members != null) {
            for (GroupMember m : members) {
                net.put(m.userId, 0L);
            }
        }
        if (expenses != null) {
            for (GroupExpense e : expenses) {
                net.put(e.paidBy, net.getOrDefault(e.paidBy, 0L) + e.totalAmount);
            }
        }
        if (splits != null) {
            for (GroupExpenseSplit s : splits) {
                net.put(s.userId, net.getOrDefault(s.userId, 0L) - s.owedAmount);
            }
        }
        if (settlements != null) {
            for (Settlement st : settlements) {
                net.put(st.fromUserId, net.getOrDefault(st.fromUserId, 0L) + st.amount);
                net.put(st.toUserId, net.getOrDefault(st.toUserId, 0L) - st.amount);
            }
        }
        return net;
    }

    public static String displayName(Map<String, UserProfile> profiles, String userId) {
        if (profiles != null && profiles.containsKey(userId)) {
            UserProfile p = profiles.get(userId);
            if (p != null && p.fullName != null && !p.fullName.trim().isEmpty()) {
                return p.fullName;
            }
        }
        return userId != null && userId.length() > 8 ? userId.substring(0, 8) : String.valueOf(userId);
    }
}
