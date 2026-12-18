package com.ptuddd.cowallet.group.detail;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.google.android.material.tabs.TabLayoutMediator;
import com.ptuddd.cowallet.core.network.SupabaseRealtimeClient;
import com.ptuddd.cowallet.core.utils.NavConstants;
import com.ptuddd.cowallet.databinding.ActivityGroupDetailBinding;
import com.ptuddd.cowallet.group.expense.GroupExpenseFormActivity;
import com.ptuddd.cowallet.group.invite_qr.GroupInviteQrActivity;

public class GroupDetailActivity extends AppCompatActivity {

    private ActivityGroupDetailBinding binding;
    private String groupId;
    private String groupName;
    private String inviteCode;
    private SupabaseRealtimeClient realtimeClient;
    private GroupExpensesFragment expensesFragment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityGroupDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        groupId = getIntent().getStringExtra(NavConstants.EXTRA_GROUP_ID);
        groupName = getIntent().getStringExtra("group_name");
        inviteCode = getIntent().getStringExtra("invite_code");

        binding.tvGroupTitle.setText(groupName != null ? groupName : "Chi tiết nhóm");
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

        expensesFragment = GroupExpensesFragment.newInstance(groupId);
        binding.viewPager.setAdapter(new FragmentStateAdapter(this) {
            @NonNull
            @Override
            public Fragment createFragment(int position) {
                if (position == 0) return expensesFragment;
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

        realtimeClient = new SupabaseRealtimeClient(this);
        realtimeClient.connectAndSubscribe("group_expenses", payload ->
                runOnUiThread(() -> {
                    if (expensesFragment != null) expensesFragment.reload();
                }));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (expensesFragment != null) expensesFragment.reload();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (realtimeClient != null) realtimeClient.disconnect();
    }
}
