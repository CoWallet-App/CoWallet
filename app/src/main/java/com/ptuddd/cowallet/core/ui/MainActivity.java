package com.ptuddd.cowallet.core.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.analytics.personal_chart.AnalyticsFragment;
import com.ptuddd.cowallet.auth.login.LoginActivity;
import com.ptuddd.cowallet.auth.login.LoginRepository;
import com.ptuddd.cowallet.core.config.SupabaseConfig;
import com.ptuddd.cowallet.core.model.AuthResponse;
import com.ptuddd.cowallet.core.session.SessionManager;
import com.ptuddd.cowallet.dashboard.DashboardFragment;
import com.ptuddd.cowallet.databinding.ActivityMainBinding;
import com.ptuddd.cowallet.group.list.GroupListFragment;
import com.ptuddd.cowallet.profile.ProfileFragment;
import com.ptuddd.cowallet.wallet.manage.WalletFragment;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SessionManager session = SessionManager.getInstance(this);
        if (SupabaseConfig.isConfigured() && !session.isLoggedIn()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (savedInstanceState == null && SupabaseConfig.isConfigured() && session.isLoggedIn()) {
            refreshSessionSilently();
        }

        setupBottomNavigation();

        if (savedInstanceState == null) {
            showTabFragment(R.id.nav_dashboard);
        }
    }

    private void refreshSessionSilently() {
        new LoginRepository(this).refreshSessionWithStatus(new LoginRepository.SessionRefreshCallback() {
            @Override
            public void onSuccess(AuthResponse data) {
            }

            @Override
            public void onSessionExpired(String message) {
                SessionManager.getInstance(MainActivity.this).clearSession();
                if (!isFinishing() && !isDestroyed()) {
                    Toast.makeText(MainActivity.this, R.string.m1_session_expired, Toast.LENGTH_LONG).show();
                    Intent intent = new Intent(MainActivity.this, LoginActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                }
            }

            @Override
            public void onNetworkError(String message) {
                // Giữ nguyên phiên khi mất mạng tạm thời
            }
        });
    }

    private void setupBottomNavigation() {
        binding.bottomNav.setOnItemSelectedListener(item -> showTabFragment(item.getItemId()));

        binding.bottomNav.setOnItemReselectedListener(item -> {
            if (getSupportFragmentManager().findFragmentById(R.id.fragmentContainer) == null) {
                showTabFragment(item.getItemId());
            }
        });
    }

    private boolean showTabFragment(int navItemId) {
        Fragment target;
        if (navItemId == R.id.nav_dashboard) {
            target = new DashboardFragment();
        } else if (navItemId == R.id.nav_wallet) {
            target = new WalletFragment();
        } else if (navItemId == R.id.nav_groups) {
            target = new GroupListFragment();
        } else if (navItemId == R.id.nav_analytics) {
            target = new AnalyticsFragment();
        } else if (navItemId == R.id.nav_profile) {
            target = new ProfileFragment();
        } else {
            return false;
        }

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, target)
                .commit();
        return true;
    }

    public void navigateToTab(int navItemId) {
        if (binding == null) {
            return;
        }
        if (binding.bottomNav.getSelectedItemId() == navItemId) {
            if (getSupportFragmentManager().findFragmentById(R.id.fragmentContainer) == null) {
                showTabFragment(navItemId);
            }
        } else {
            binding.bottomNav.setSelectedItemId(navItemId);
        }
    }
}
