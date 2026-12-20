package com.ptuddd.cowallet.group.list;

import android.content.Context;

import com.ptuddd.cowallet.core.model.Group;
import com.ptuddd.cowallet.core.model.GroupExpense;
import com.ptuddd.cowallet.core.model.GroupMember;
import com.ptuddd.cowallet.core.model.Settlement;
import com.ptuddd.cowallet.core.network.ApiClient;
import com.ptuddd.cowallet.group.GroupApi;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
        Group g = new Group();
        g.name = name;
        g.inviteCode = inviteCode;
        g.createdBy = userId;

        api.createGroup("return=representation", g).enqueue(new Callback<List<Group>>() {
            @Override
            public void onResponse(Call<List<Group>> call, Response<List<Group>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    Group created = response.body().get(0);
                    GroupMember owner = new GroupMember();
                    owner.groupId = created.id;
                    owner.userId = userId;
                    owner.role = "owner";
                    api.addGroupMember("return=representation", owner).enqueue(new Callback<List<GroupMember>>() {
                        @Override
                        public void onResponse(Call<List<GroupMember>> call2, Response<List<GroupMember>> res2) {
                            callback.onSuccess(created);
                        }

                        @Override
                        public void onFailure(Call<List<GroupMember>> call2, Throwable t) {
                            callback.onSuccess(created);
                        }
                    });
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

    public void joinGroupByCode(String code, String userId, RepoCallback<Group> callback) {
        api.findGroupByInviteCode("eq." + code.trim().toUpperCase()).enqueue(new Callback<List<Group>>() {
            @Override
            public void onResponse(Call<List<Group>> call, Response<List<Group>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    Group group = response.body().get(0);
                    GroupMember member = new GroupMember();
                    member.groupId = group.id;
                    member.userId = userId;
                    member.role = "member";
                    api.addGroupMember("return=representation", member).enqueue(new Callback<List<GroupMember>>() {
                        @Override
                        public void onResponse(Call<List<GroupMember>> call2, Response<List<GroupMember>> res2) {
                            if (res2.isSuccessful()) {
                                callback.onSuccess(group);
                            } else {
                                callback.onError("Bạn đã ở trong nhóm hoặc không thể tham gia (" + res2.code() + ")");
                            }
                        }

                        @Override
                        public void onFailure(Call<List<GroupMember>> call2, Throwable t) {
                            callback.onError("Lỗi kết nối: " + t.getMessage());
                        }
                    });
                } else {
                    callback.onError("Không tìm thấy nhóm với mã mời: " + code);
                }
            }

            @Override
            public void onFailure(Call<List<Group>> call, Throwable t) {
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
}
