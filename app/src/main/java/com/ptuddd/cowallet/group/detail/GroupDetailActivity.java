package com.ptuddd.cowallet.group.detail;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayoutMediator;
import com.google.gson.JsonObject;
import com.ptuddd.cowallet.core.network.SupabaseRealtimeClient;
import com.ptuddd.cowallet.core.utils.NavConstants;
import com.ptuddd.cowallet.databinding.ActivityGroupDetailBinding;
import com.ptuddd.cowallet.group.expense.GroupExpenseFormActivity;
import com.ptuddd.cowallet.group.invite_qr.GroupInviteQrActivity;
import com.ptuddd.cowallet.group.list.GroupRepository;

public class GroupDetailActivity extends AppCompatActivity {

    private ActivityGroupDetailBinding binding;
    private GroupRepository repository;
    private String groupId;
    private String groupName;
    private String inviteCode;
    private SupabaseRealtimeClient realtimeClient;
    private final Handler realtimeHandler = new Handler(Looper.getMainLooper());
    private final Runnable debouncedReload = this::reloadChildFragments;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityGroupDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = new GroupRepository(this);
        groupId = getIntent().getStringExtra(NavConstants.EXTRA_GROUP_ID);
        groupName = getIntent().getStringExtra("group_name");
        inviteCode = getIntent().getStringExtra("invite_code");

        binding.tvGroupTitle.setText(groupName != null ? groupName : "Chi tiết nhóm");
        binding.tvGroupTitle.setOnClickListener(v -> showRenameGroupDialog());
        binding.btnBack.setOnClickListener(v -> finish());

        binding.btnInviteQr.setOnClickListener(v -> {
            Intent intent = new Intent(this, GroupInviteQrActivity.class);
            intent.putExtra("group_name", groupName);
            intent.putExtra("invite_code", inviteCode);
            startActivity(intent);
        });

        binding.fabAddExpense.setOnClickListener(v -> {
            Intent intent = new Intent(this, GroupExpenseFormActivity.class);
            intent.putExtra(NavConstants.EXTRA_GROUP_ID, groupId);
            startActivity(intent);
        });

        binding.viewPager.setAdapter(new FragmentStateAdapter(this) {
            @NonNull
            @Override
            public Fragment createFragment(int position) {
                if (position == 0) return GroupExpensesFragment.newInstance(groupId);
                if (position == 1) return GroupDebtsFragment.newInstance(groupId);
                return GroupMembersFragment.newInstance(groupId);
            }

            @Override
            public int getItemCount() {
                return 3;
            }
        });

        new TabLayoutMediator(binding.tabLayout, binding.viewPager, (tab, position) -> {
            if (position == 0) tab.setText("Khoản chi");
            else if (position == 1) tab.setText("Công nợ");
            else tab.setText("Thành viên");
        }).attach();

        binding.viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                if (position == 0) {
                    binding.fabAddExpense.show();
                } else {
                    binding.fabAddExpense.hide();
                }
            }
        });

        if (groupId != null) {
            realtimeClient = new SupabaseRealtimeClient(this);
            realtimeClient.subscribeToGroup(groupId, new SupabaseRealtimeClient.RealtimeListener() {
                @Override
                public void onConnected() {
                }

                @Override
                public void onPostgresChange(String table, String eventType, @Nullable JsonObject record) {
                    if (!isFinishing() && !isDestroyed()) {
                        realtimeHandler.removeCallbacks(debouncedReload);
                        realtimeHandler.postDelayed(debouncedReload, 350);
                    }
                }

                @Override
                public void onError(String message) {
                }
            });
        }
    }

    private void showRenameGroupDialog() {
        EditText input = new EditText(this);
        input.setText(groupName);
        new AlertDialog.Builder(this)
                .setTitle("Đổi tên nhóm")
                .setView(input)
                .setPositiveButton("Lưu", (d, w) -> {
                    String newName = input.getText().toString().trim();
                    if (TextUtils.isEmpty(newName)) return;
                    repository.updateGroupName(groupId, newName, new GroupRepository.RepoCallback<Void>() {
                        @Override
                        public void onSuccess(Void data) {
                            if (isFinishing() || isDestroyed()) return;
                            groupName = newName;
                            binding.tvGroupTitle.setText(newName);
                            Toast.makeText(GroupDetailActivity.this, "Đã đổi tên nhóm", Toast.LENGTH_SHORT).show();
                        }

                        @Override
                        public void onError(String message) {
                            if (isFinishing() || isDestroyed()) return;
                            Toast.makeText(GroupDetailActivity.this, message, Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void reloadChildFragments() {
        for (Fragment f : getSupportFragmentManager().getFragments()) {
            if (f instanceof GroupExpensesFragment) ((GroupExpensesFragment) f).reload();
            else if (f instanceof GroupDebtsFragment) ((GroupDebtsFragment) f).reload();
            else if (f instanceof GroupMembersFragment) ((GroupMembersFragment) f).reload();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        reloadChildFragments();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        realtimeHandler.removeCallbacks(debouncedReload);
        if (realtimeClient != null) realtimeClient.disconnect();
    }
}
