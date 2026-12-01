package com.ptuddd.cowallet.group.list;

import android.content.Context;

import androidx.annotation.NonNull;

import com.ptuddd.cowallet.core.model.Group;
import com.ptuddd.cowallet.core.network.ApiClient;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.group.GroupApi;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Quản lý danh sách Nhóm (group/list/).
 */
public class GroupRepository {

    private final GroupApi api;

    public GroupRepository(Context context) {
        this.api = ApiClient.getRetrofit(context).create(GroupApi.class);
    }

    public void getMyGroups(ResultCallback<List<Group>> callback) {
        api.getGroups("created_at.desc").enqueue(new Callback<List<Group>>() {
            @Override
            public void onResponse(@NonNull Call<List<Group>> call, @NonNull Response<List<Group>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    callback.onSuccess(response.body());
                } else {
                    callback.onError("Không tải được danh sách nhóm (HTTP " + response.code() + ")");
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Group>> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
            }
        });
    }
}
