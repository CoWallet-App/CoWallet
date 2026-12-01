package com.ptuddd.cowallet.core.ui;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.analytics.personal_chart.AnalyticsFragment;
import com.ptuddd.cowallet.dashboard.DashboardFragment;
import com.ptuddd.cowallet.databinding.ActivityMainBinding;
import com.ptuddd.cowallet.group.list.GroupListFragment;
import com.ptuddd.cowallet.profile.WalletProfileFragment;

/**
 * Màn hình chính của CoWallet chứa BottomNavigationView với 4 tab ứng với 4 Module:
 * - Tab 1 (M2): Tổng quan & Thu–Chi cá nhân
 * - Tab 2 (M1): Ví tiền, Mục tiêu tiết kiệm & Tài khoản
 * - Tab 3 (M3): Quỹ Nhóm & Chia tiền Realtime
 * - Tab 4 (M4): Báo cáo, Lịch dòng tiền & Tiện ích
 */
public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // TODO (TV1): Bật kiểm tra đăng nhập sau khi hoàn thiện LoginActivity & Supabase Auth:
        // if (!SessionManager.getInstance(this).isLoggedIn()) {
        //     startActivity(new Intent(this, LoginActivity.class));
        //     finish();
        //     return;
        // }

        setupBottomNavigation();

        if (savedInstanceState == null) {
            binding.bottomNav.setSelectedItemId(R.id.nav_dashboard);
        }
    }

    private void setupBottomNavigation() {
        binding.bottomNav.setOnItemSelectedListener(item -> {
            Fragment target;
            int id = item.getItemId();
            if (id == R.id.nav_dashboard) {
                target = new DashboardFragment();
            } else if (id == R.id.nav_wallet) {
                target = new WalletProfileFragment();
            } else if (id == R.id.nav_groups) {
                target = new GroupListFragment();
            } else if (id == R.id.nav_analytics) {
                target = new AnalyticsFragment();
            } else {
                return false;
            }

            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragmentContainer, target)
                    .commit();
            return true;
        });
    }
}
