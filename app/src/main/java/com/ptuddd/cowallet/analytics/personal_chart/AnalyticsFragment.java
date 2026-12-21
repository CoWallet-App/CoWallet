package com.ptuddd.cowallet.analytics.personal_chart;

import android.Manifest;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieEntry;
import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.analytics.reminder.ReminderScheduler;
import com.ptuddd.cowallet.core.model.Budget;
import com.ptuddd.cowallet.core.model.Category;
import com.ptuddd.cowallet.core.model.Group;
import com.ptuddd.cowallet.core.model.GroupExpense;
import com.ptuddd.cowallet.core.model.Transaction;
import com.ptuddd.cowallet.core.model.UserProfile;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.databinding.FragmentAnalyticsPersonalBinding;

import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

public class AnalyticsFragment extends Fragment {

    private FragmentAnalyticsPersonalBinding binding;
    private AnalyticsRepository repository;

    private final List<Transaction> transactions = new ArrayList<>();
    private final List<Group> myGroups = new ArrayList<>();
    private final List<GroupExpense> groupExpenses = new ArrayList<>();
    private final List<Category> categories = new ArrayList<>();
    private final List<Budget> budgets = new ArrayList<>();
    private final List<AnalyticsReminder> reminders = new ArrayList<>();

    private final Map<String, String> memberNames = new HashMap<>();
    private final Map<String, Long> categoryTotals = new HashMap<>();
    private final Map<String, Long> monthlyExpenseByCategory = new HashMap<>();

    private String selectedTab = "personal";
    private String selectedPeriod = "month";
    private String selectedGroupId = null;

    private int transactionRequestId = 0;
    private int groupRequestId = 0;

    private long totalIncome = 0;
    private long totalExpense = 0;
    private boolean groupSpinnerReady = false;

    private ActivityResultLauncher<String> csvLauncher;
    private ActivityResultLauncher<String> pdfLauncher;
    private ActivityResultLauncher<String> notificationPermissionLauncher;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        csvLauncher = registerForActivityResult(
                new ActivityResultContracts.CreateDocument("text/csv"),
                uri -> {
                    if (uri != null) exportCsv(uri);
                }
        );

        pdfLauncher = registerForActivityResult(
                new ActivityResultContracts.CreateDocument("application/pdf"),
                uri -> {
                    if (uri != null) exportPdf(uri);
                }
        );

        notificationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (!granted && isAdded()) {
                        Toast.makeText(requireContext(),
                                "Cần cấp quyền Thông báo để nhận nhắc nhở tự động.",
                                Toast.LENGTH_SHORT).show();
                    }
                }
        );
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentAnalyticsPersonalBinding.inflate(inflater, container, false);
        repository = new AnalyticsRepository(requireContext());

        setupTabs();
        setupPeriods();
        setupCharts();
        setupButtons();
        setupBuiltInReminders();

        loadCategories();
        loadMonthlySpendingForBudgets();
        loadTransactions();
        loadBudgets();

        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void setupTabs() {
        binding.tabPersonal.setOnClickListener(v -> showContent("personal"));
        binding.tabGroup.setOnClickListener(v -> showContent("group"));
        binding.tabBudget.setOnClickListener(v -> showContent("budget"));
        binding.tabReminder.setOnClickListener(v -> showContent("reminder"));
        showContent("personal");
    }

    private void showContent(String tab) {
        if (binding == null || !isAdded()) return;
        selectedTab = tab;

        binding.layoutPersonal.setVisibility(View.GONE);
        binding.layoutGroup.setVisibility(View.GONE);
        binding.layoutBudget.setVisibility(View.GONE);
        binding.layoutReminder.setVisibility(View.GONE);

        resetTabStyle();

        switch (tab) {
            case "group":
                binding.layoutGroup.setVisibility(View.VISIBLE);
                selectTab(binding.tabGroup);
                loadMyGroupsAndExpenses();
                break;

            case "budget":
                binding.layoutBudget.setVisibility(View.VISIBLE);
                selectTab(binding.tabBudget);
                loadMonthlySpendingForBudgets();
                loadBudgets();
                break;

            case "reminder":
                binding.layoutReminder.setVisibility(View.VISIBLE);
                selectTab(binding.tabReminder);
                loadReminders();
                break;

            case "personal":
            default:
                binding.layoutPersonal.setVisibility(View.VISIBLE);
                selectTab(binding.tabPersonal);
                loadTransactions();
                break;
        }
    }

    private void resetTabStyle() {
        int inactiveColor = ContextCompat.getColor(requireContext(), R.color.cw_text_secondary);
        TextView[] tabs = {binding.tabPersonal, binding.tabGroup, binding.tabBudget, binding.tabReminder};
        for (TextView tab : tabs) {
            tab.setBackground(null);
            tab.setTextColor(inactiveColor);
            tab.setTypeface(null, Typeface.NORMAL);
        }
    }

    private void selectTab(TextView tab) {
        tab.setBackgroundResource(R.drawable.bg_analytics_tab_selected);
        tab.setTextColor(ContextCompat.getColor(requireContext(), R.color.cw_on_primary));
        tab.setTypeface(null, Typeface.BOLD);
    }

    private void setupPeriods() {
        binding.rbWeek.setOnClickListener(v -> changePeriod("week"));
        binding.rbMonth.setOnClickListener(v -> changePeriod("month"));
        binding.rbYear.setOnClickListener(v -> changePeriod("year"));
        updatePeriodStyle();
    }

    private void changePeriod(String period) {
        selectedPeriod = period;
        updatePeriodStyle();
        loadTransactions();
        if ("group".equals(selectedTab)) {
            loadGroupExpenses();
        }
    }

    private void updatePeriodStyle() {
        if (binding == null || !isAdded()) return;
        int activeText = ContextCompat.getColor(requireContext(), R.color.cw_on_primary);
        int inactiveText = ContextCompat.getColor(requireContext(), R.color.cw_text_secondary);

        TextView[] buttons = {binding.rbWeek, binding.rbMonth, binding.rbYear};
        String[] keys = {"week", "month", "year"};
        for (int i = 0; i < buttons.length; i++) {
            boolean active = keys[i].equals(selectedPeriod);
            buttons[i].setBackgroundResource(active ? R.drawable.bg_analytics_tab_selected : 0);
            buttons[i].setTextColor(active ? activeText : inactiveText);
            buttons[i].setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
        }

        String label = AnalyticsDateHelper.getPeriodLabel(selectedPeriod);
        binding.tvPeriodLabel.setText(label);
        binding.tvGroupPeriodSubtitle.setText("Kỳ: " + label);
    }

    private void setupCharts() {
        AnalyticsChartHelper.setupPieChart(binding.pieChart);
        AnalyticsChartHelper.setupBarChart(binding.barChart);
        AnalyticsChartHelper.setupPieChart(binding.groupPieChart);
    }

    private void setupButtons() {
        binding.btnQuickExport.setOnClickListener(v -> showExportDialog());
        binding.btnExportReport.setOnClickListener(v -> showExportDialog());
        binding.btnAddBudget.setOnClickListener(v -> showBudgetDialog(null));
        binding.btnAddReminder.setOnClickListener(v -> showAddReminderDialog());
    }

    // ==================== TAB 1: CÁ NHÂN ====================

    private void loadCategories() {
        repository.getCategories(new ResultCallback<List<Category>>() {
            @Override
            public void onSuccess(List<Category> result) {
                if (!isAdded() || binding == null) return;
                categories.clear();
                if (result != null) categories.addAll(result);
                updateReport();
                renderBudgets();
            }

            @Override
            public void onError(String error) {
                showError("Không tải được danh mục: " + error);
            }
        });
    }

    private void loadTransactions() {
        if (repository == null || !isAdded() || binding == null) return;
        final int reqId = ++transactionRequestId;
        final String periodAtReq = selectedPeriod;
        String[] range = AnalyticsDateHelper.getDateRange(periodAtReq);

        repository.getTransactionsByRange(range[0], range[1], new ResultCallback<List<Transaction>>() {
            @Override
            public void onSuccess(List<Transaction> result) {
                if (!isAdded() || binding == null) return;
                if (reqId != transactionRequestId || !periodAtReq.equals(selectedPeriod)) return;

                transactions.clear();
                if (result != null) transactions.addAll(result);
                updateReport();
            }

            @Override
            public void onError(String error) {
                if (!isAdded() || binding == null) return;
                if (reqId != transactionRequestId) return;
                showError("Không tải được giao dịch: " + error);
            }
        });
    }

    private void loadMonthlySpendingForBudgets() {
        if (repository == null || !isAdded()) return;
        String[] monthRange = AnalyticsDateHelper.getDateRange("month");
        repository.getTransactionsByRange(monthRange[0], monthRange[1], new ResultCallback<List<Transaction>>() {
            @Override
            public void onSuccess(List<Transaction> result) {
                if (!isAdded() || binding == null) return;
                monthlyExpenseByCategory.clear();
                if (result != null) {
                    for (Transaction tx : result) {
                        if (tx == null || !"EXPENSE".equalsIgnoreCase(tx.type)) continue;
                        String key = tx.categoryId != null && !tx.categoryId.trim().isEmpty() ? tx.categoryId : "other";
                        long old = monthlyExpenseByCategory.containsKey(key) ? monthlyExpenseByCategory.get(key) : 0L;
                        monthlyExpenseByCategory.put(key, old + Math.max(0L, tx.amount));
                    }
                }
                renderBudgets();
            }

            @Override
            public void onError(String error) {
            }
        });
    }

    private void updateReport() {
        if (binding == null || !isAdded()) return;

        totalIncome = 0;
        totalExpense = 0;
        categoryTotals.clear();

        for (Transaction tx : transactions) {
            if (tx == null) continue;
            long amount = Math.max(0L, tx.amount);
            if ("INCOME".equalsIgnoreCase(tx.type)) {
                totalIncome += amount;
            } else if ("EXPENSE".equalsIgnoreCase(tx.type)) {
                totalExpense += amount;
                String key = tx.categoryId != null && !tx.categoryId.trim().isEmpty() ? tx.categoryId : "other";
                long old = categoryTotals.containsKey(key) ? categoryTotals.get(key) : 0L;
                categoryTotals.put(key, old + amount);
            }
        }

        long balance = totalIncome - totalExpense;
        binding.tvIncome.setText("+" + formatMoney(totalIncome));
        binding.tvExpense.setText("-" + formatMoney(totalExpense));
        binding.tvBalance.setText((balance < 0 ? "-" : "") + formatMoney(Math.abs(balance)));
        binding.tvBalance.setTextColor(ContextCompat.getColor(
                requireContext(),
                balance < 0 ? R.color.cw_expense : R.color.cw_text_primary
        ));

        renderCharts();
    }

    private void renderCharts() {
        if (binding == null || !isAdded()) return;

        List<String> pieLabels = new ArrayList<>();
        List<Float> pieValues = new ArrayList<>();
        String topCategoryId = null;
        long topAmount = 0;

        for (Map.Entry<String, Long> entry : categoryTotals.entrySet()) {
            if (entry.getValue() <= 0) continue;
            pieLabels.add(getCategoryName(entry.getKey()));
            pieValues.add(entry.getValue().floatValue());
            if (entry.getValue() > topAmount) {
                topAmount = entry.getValue();
                topCategoryId = entry.getKey();
            }
        }

        List<PieEntry> pieEntries = AnalyticsChartHelper.createPieEntries(pieLabels, pieValues);
        String center = totalExpense > 0 ? "Tổng chi\n" + formatMoney(totalExpense) : "Tổng chi\n0 đ";
        AnalyticsChartHelper.showPieChart(binding.pieChart, pieEntries, center);

        if (topCategoryId != null && totalExpense > 0) {
            float pct = (topAmount * 100f) / totalExpense;
            binding.tvTopCategory.setText(String.format(
                    Locale.getDefault(),
                    "Chi nhiều nhất: %s (%.0f%% • %s)",
                    getCategoryName(topCategoryId), pct, formatMoney(topAmount)
            ));
        } else {
            binding.tvTopCategory.setText("Chưa có dữ liệu chi tiêu trong kỳ");
        }

        List<BarEntry> barEntries = new ArrayList<>();
        barEntries.add(new BarEntry(0f, totalIncome));
        barEntries.add(new BarEntry(1f, totalExpense));
        List<String> barLabels = new ArrayList<>();
        barLabels.add("Thu nhập");
        barLabels.add("Chi tiêu");
        AnalyticsChartHelper.showBarChart(binding.barChart, barEntries, barLabels);
    }

    private String getCategoryName(String categoryId) {
        return AnalyticsBudgetHelper.findCategoryName(categories, categoryId);
    }

    // ==================== TAB 2: THỐNG KÊ NHÓM ====================

    private void loadMyGroupsAndExpenses() {
        if (repository == null || !isAdded() || binding == null) return;
        repository.getMyGroups(new ResultCallback<List<Group>>() {
            @Override
            public void onSuccess(List<Group> result) {
                if (!isAdded() || binding == null) return;
                myGroups.clear();
                if (result != null) myGroups.addAll(result);

                List<String> labels = new ArrayList<>();
                labels.add("Tất cả nhóm (" + myGroups.size() + ")");
                int selectedIdx = 0;
                for (int i = 0; i < myGroups.size(); i++) {
                    Group g = myGroups.get(i);
                    labels.add(g.name != null && !g.name.trim().isEmpty() ? g.name : "Nhóm");
                    if (selectedGroupId != null && selectedGroupId.equals(g.id)) {
                        selectedIdx = i + 1;
                    }
                }

                groupSpinnerReady = false;
                ArrayAdapter<String> adapter = new ArrayAdapter<>(
                        requireContext(),
                        android.R.layout.simple_spinner_item,
                        labels
                );
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                binding.spinnerGroupFilter.setAdapter(adapter);
                binding.spinnerGroupFilter.setSelection(selectedIdx);
                binding.spinnerGroupFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                        if (!groupSpinnerReady) {
                            groupSpinnerReady = true;
                            return;
                        }
                        selectedGroupId = position == 0 ? null : myGroups.get(position - 1).id;
                        loadGroupExpenses();
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                    }
                });

                loadGroupExpenses();
            }

            @Override
            public void onError(String error) {
                loadGroupExpenses();
            }
        });
    }

    private void loadGroupExpenses() {
        if (repository == null || !isAdded() || binding == null) return;
        final int reqId = ++groupRequestId;
        final String periodAtReq = selectedPeriod;
        String[] range = AnalyticsDateHelper.getDateRange(periodAtReq);

        repository.getGroupExpensesByRange(selectedGroupId, range[0], range[1], new ResultCallback<List<GroupExpense>>() {
            @Override
            public void onSuccess(List<GroupExpense> result) {
                if (!isAdded() || binding == null || reqId != groupRequestId) return;

                groupExpenses.clear();
                memberNames.clear();
                if (result != null) groupExpenses.addAll(result);

                if (groupExpenses.isEmpty()) {
                    renderGroupReport();
                    return;
                }

                repository.getProfilesByIds(groupExpenses, new ResultCallback<List<UserProfile>>() {
                    @Override
                    public void onSuccess(List<UserProfile> profiles) {
                        if (!isAdded() || binding == null || reqId != groupRequestId) return;
                        memberNames.clear();
                        if (profiles != null) {
                            for (UserProfile p : profiles) {
                                if (p == null || p.id == null) continue;
                                String name = p.fullName != null && !p.fullName.trim().isEmpty()
                                        ? p.fullName.trim()
                                        : (p.email != null ? p.email.split("@")[0] : "Thành viên");
                                memberNames.put(p.id, name);
                            }
                        }
                        renderGroupReport();
                    }

                    @Override
                    public void onError(String error) {
                        if (!isAdded() || binding == null || reqId != groupRequestId) return;
                        renderGroupReport();
                    }
                });
            }

            @Override
            public void onError(String error) {
                if (!isAdded() || binding == null || reqId != groupRequestId) return;
                showError("Không tải được dữ liệu nhóm: " + error);
            }
        });
    }

    private void renderGroupReport() {
        if (binding == null || !isAdded()) return;
        Context ctx = requireContext();

        binding.groupExpenseContainer.removeAllViews();
        binding.groupMemberContainer.removeAllViews();

        long total = 0;
        Map<String, Long> expenseByTitle = new LinkedHashMap<>();
        Map<String, Long> expenseByMember = new LinkedHashMap<>();

        for (GroupExpense e : groupExpenses) {
            if (e == null) continue;
            long amt = Math.max(0L, e.totalAmount);
            total += amt;
            String title = e.title != null && !e.title.trim().isEmpty() ? e.title.trim() : "Khoản chi nhóm";
            expenseByTitle.put(title, (expenseByTitle.containsKey(title) ? expenseByTitle.get(title) : 0L) + amt);
            String payer = e.paidBy != null && !e.paidBy.trim().isEmpty() ? e.paidBy : "unknown";
            expenseByMember.put(payer, (expenseByMember.containsKey(payer) ? expenseByMember.get(payer) : 0L) + amt);
        }

        binding.tvGroupExpense.setText(formatMoney(total));

        if (groupExpenses.isEmpty()) {
            AnalyticsChartHelper.showPieChart(binding.groupPieChart, new ArrayList<>(), "0 đ");
            addEmptyMessage(binding.groupMemberContainer, "Chưa có dữ liệu chi trả thành viên.");
            addEmptyMessage(binding.groupExpenseContainer, "Chưa có khoản chi nhóm nào trong kỳ này.");
            return;
        }

        List<String> labels = new ArrayList<>();
        List<Float> values = new ArrayList<>();
        for (Map.Entry<String, Long> entry : expenseByTitle.entrySet()) {
            labels.add(entry.getKey());
            values.add(entry.getValue().floatValue());
        }
        AnalyticsChartHelper.showPieChart(
                binding.groupPieChart,
                AnalyticsChartHelper.createPieEntries(labels, values),
                "Tổng chi\n" + formatMoney(total)
        );

        // Render member contribution progress bars (matches mockup)
        int textPrimary = ContextCompat.getColor(ctx, R.color.cw_text_primary);
        int textSecondary = ContextCompat.getColor(ctx, R.color.cw_text_secondary);
        int[] memberColors = {0xFF4A7EFF, 0xFFFFB800, 0xFFFF628B, 0xFF16A34A, 0xFF8B5CF6};
        int colorIndex = 0;
        String myUid = repository.getUserId();

        for (Map.Entry<String, Long> entry : expenseByMember.entrySet()) {
            String memberName = getMemberName(entry.getKey());
            if (myUid != null && myUid.equals(entry.getKey())) {
                memberName += " (Bạn)";
            }
            long amt = entry.getValue();
            float pct = total > 0 ? (amt * 100f) / total : 0f;
            int barColor = memberColors[colorIndex % memberColors.length];
            colorIndex++;

            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            rowParams.bottomMargin = dp(12);
            row.setLayoutParams(rowParams);

            LinearLayout labelRow = new LinearLayout(ctx);
            labelRow.setOrientation(LinearLayout.HORIZONTAL);
            TextView tvName = new TextView(ctx);
            tvName.setText(memberName);
            tvName.setTextColor(textPrimary);
            tvName.setTextSize(13.5f);
            tvName.setTypeface(null, Typeface.BOLD);
            labelRow.addView(tvName, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvStat = new TextView(ctx);
            tvStat.setText(String.format(Locale.getDefault(), "%.0f%% • %s", pct, formatMoney(amt)));
            tvStat.setTextColor(textSecondary);
            tvStat.setTextSize(12.5f);
            labelRow.addView(tvStat);
            row.addView(labelRow);

            LinearLayout track = new LinearLayout(ctx);
            track.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams trackParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(7)
            );
            trackParams.topMargin = dp(6);
            row.addView(track, trackParams);
            AnalyticsBudgetHelper.renderProgressTrack(ctx, track, pct, barColor);

            binding.groupMemberContainer.addView(row);
        }

        // Render formatted group expense cards
        int surface = ContextCompat.getColor(ctx, R.color.cw_surface);
        int outline = ContextCompat.getColor(ctx, R.color.cw_outline);
        int secondaryBlue = ContextCompat.getColor(ctx, R.color.cw_secondary);

        for (GroupExpense e : groupExpenses) {
            if (e == null) continue;
            LinearLayout card = new LinearLayout(ctx);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(14), dp(12), dp(14), dp(12));

            GradientDrawable bg = new GradientDrawable();
            bg.setColor(surface);
            bg.setCornerRadius(dp(14));
            bg.setStroke(dp(1), outline);
            card.setBackground(bg);

            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            cp.bottomMargin = dp(8);
            card.setLayoutParams(cp);

            LinearLayout left = new LinearLayout(ctx);
            left.setOrientation(LinearLayout.VERTICAL);
            TextView tvTitle = new TextView(ctx);
            tvTitle.setText(e.title != null && !e.title.trim().isEmpty() ? e.title : "Khoản chi nhóm");
            tvTitle.setTextColor(textPrimary);
            tvTitle.setTextSize(14f);
            tvTitle.setTypeface(null, Typeface.BOLD);
            left.addView(tvTitle);

            TextView tvMeta = new TextView(ctx);
            tvMeta.setText("Người ứng: " + getMemberName(e.paidBy) + " • " + formatDateShort(e.expenseDate));
            tvMeta.setTextColor(textSecondary);
            tvMeta.setTextSize(12f);
            tvMeta.setPadding(0, dp(3), 0, 0);
            left.addView(tvMeta);
            card.addView(left, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvAmt = new TextView(ctx);
            tvAmt.setText(formatMoney(e.totalAmount));
            tvAmt.setTextColor(secondaryBlue);
            tvAmt.setTextSize(14f);
            tvAmt.setTypeface(null, Typeface.BOLD);
            card.addView(tvAmt);

            binding.groupExpenseContainer.addView(card);
        }
    }

    private String getMemberName(String userId) {
        if (userId == null || userId.trim().isEmpty() || "unknown".equals(userId)) {
            return "Thành viên";
        }
        String name = memberNames.get(userId);
        if (name != null && !name.isEmpty()) return name;
        return userId.length() > 8 ? userId.substring(0, 8) : userId;
    }

    // ==================== TAB 3: NGÂN SÁCH THÁNG ====================

    private String getCurrentMonthKey() {
        return new SimpleDateFormat("yyyy-MM", Locale.US).format(new Date());
    }

    private void loadBudgets() {
        if (repository == null || !isAdded()) return;
        String monthKey = getCurrentMonthKey();
        repository.getBudgets(monthKey, new ResultCallback<List<Budget>>() {
            @Override
            public void onSuccess(List<Budget> result) {
                if (!isAdded() || binding == null) return;
                budgets.clear();
                if (result != null) budgets.addAll(result);
                renderBudgets();
            }

            @Override
            public void onError(String error) {
                showError("Không tải được ngân sách: " + error);
            }
        });
    }

    private void renderBudgets() {
        if (binding == null || !isAdded()) return;
        Context ctx = requireContext();
        String monthKey = getCurrentMonthKey();
        String monthLabel = new SimpleDateFormat("MM/yyyy", Locale.getDefault()).format(new Date());
        binding.tvBudgetTitle.setText("Ngân sách " + monthLabel);
        binding.tvBudgetSummaryMonth.setText("Tổng ngân sách T" + new SimpleDateFormat("MM", Locale.getDefault()).format(new Date()));

        long totalLimit = 0;
        long totalSpent = 0;
        for (Budget b : budgets) {
            if (b == null) continue;
            long limit = Math.max(0L, b.limitAmount);
            long spent = b.categoryId != null && monthlyExpenseByCategory.containsKey(b.categoryId)
                    ? monthlyExpenseByCategory.get(b.categoryId)
                    : 0L;
            totalLimit += limit;
            totalSpent += spent;

            if (limit > 0) {
                float pct = (spent * 100f) / limit;
                ReminderScheduler.notifyBudgetAlertIfNeeded(ctx, monthKey, b.categoryId, getCategoryName(b.categoryId), pct);
            }
        }

        float totalPct = totalLimit > 0 ? (totalSpent * 100f) / totalLimit : 0f;
        int summaryColor = ContextCompat.getColor(
                ctx,
                totalPct >= 100f ? R.color.cw_expense : (totalPct >= 80f ? R.color.cw_gold : R.color.cw_income)
        );
        binding.tvBudgetSummaryAmount.setText(formatMoney(totalSpent) + " / " + formatMoney(totalLimit));
        binding.tvBudgetSummaryAmount.setTextColor(summaryColor);
        binding.tvBudgetSummaryPercent.setText(String.format(Locale.getDefault(), "(%.1f%%)", totalPct));
        AnalyticsBudgetHelper.renderProgressTrack(ctx, binding.budgetSummaryProgressTrack, totalPct, summaryColor);

        AnalyticsBudgetHelper.renderBudgets(
                ctx,
                binding.budgetContainer,
                budgets,
                categories,
                monthlyExpenseByCategory,
                new AnalyticsBudgetHelper.BudgetActionListener() {
                    @Override
                    public void onEdit(Budget budget) {
                        showBudgetDialog(budget);
                    }

                    @Override
                    public void onDelete(Budget budget) {
                        confirmDeleteBudget(budget);
                    }
                }
        );
    }

    private void showBudgetDialog(@Nullable Budget editingBudget) {
        if (!isAdded()) return;

        List<Category> expenseCategories = new ArrayList<>();
        for (Category c : categories) {
            if (c != null && ("EXPENSE".equalsIgnoreCase(c.type) || (editingBudget != null && c.id != null && c.id.equals(editingBudget.categoryId)))) {
                expenseCategories.add(c);
            }
        }
        if (expenseCategories.isEmpty()) {
            showError("Chưa có danh mục chi tiêu. Vui lòng thử lại.");
            loadCategories();
            return;
        }

        Context ctx = requireContext();
        LinearLayout layout = new LinearLayout(ctx);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        layout.setPadding(pad, pad, pad, pad);

        TextView label = new TextView(ctx);
        label.setText("Danh mục chi tiêu");
        layout.addView(label);

        Spinner spinner = new Spinner(ctx);
        List<String> names = new ArrayList<>();
        int selectedPos = 0;
        for (int i = 0; i < expenseCategories.size(); i++) {
            Category c = expenseCategories.get(i);
            names.add(c.name != null ? c.name : "Danh mục khác");
            if (editingBudget != null && editingBudget.categoryId != null && editingBudget.categoryId.equals(c.id)) {
                selectedPos = i;
            }
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(ctx, android.R.layout.simple_spinner_item, names);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setSelection(selectedPos);
        if (editingBudget != null) {
            spinner.setEnabled(false);
        }
        layout.addView(spinner);

        EditText amountInput = new EditText(ctx);
        amountInput.setHint("Hạn mức tháng (VNĐ)");
        amountInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        if (editingBudget != null) {
            amountInput.setText(String.valueOf(editingBudget.limitAmount));
        }
        layout.addView(amountInput);

        new AlertDialog.Builder(ctx)
                .setTitle(editingBudget == null ? "Đặt hạn mức ngân sách" : "Chỉnh sửa ngân sách")
                .setView(layout)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Lưu", (dialog, which) -> {
                    int pos = spinner.getSelectedItemPosition();
                    if (pos < 0 || pos >= expenseCategories.size()) return;
                    String amtText = amountInput.getText().toString().trim();
                    long amount;
                    try {
                        amount = Long.parseLong(amtText);
                    } catch (NumberFormatException e) {
                        showError("Hạn mức không hợp lệ.");
                        return;
                    }
                    if (amount <= 0) {
                        showError("Hạn mức phải lớn hơn 0.");
                        return;
                    }

                    Category chosen = expenseCategories.get(pos);
                    if (editingBudget == null) {
                        for (Budget existing : budgets) {
                            if (existing != null && chosen.id != null && chosen.id.equals(existing.categoryId)) {
                                showError("Danh mục \"" + chosen.name + "\" đã có ngân sách tháng này. Hãy bấm Sửa.");
                                return;
                            }
                        }
                    }

                    Map<String, Object> body = new HashMap<>();
                    body.put("category_id", chosen.id);
                    body.put("month_key", getCurrentMonthKey());
                    body.put("limit_amount", amount);

                    if (editingBudget == null) {
                        repository.createBudget(body, new ResultCallback<List<Budget>>() {
                            @Override
                            public void onSuccess(List<Budget> result) {
                                if (!isAdded()) return;
                                Toast.makeText(requireContext(), "Đã thêm ngân sách tháng.", Toast.LENGTH_SHORT).show();
                                loadBudgets();
                            }

                            @Override
                            public void onError(String error) {
                                showError("Không thêm được ngân sách: " + error);
                            }
                        });
                    } else {
                        repository.updateBudget(editingBudget.id, body, new ResultCallback<List<Budget>>() {
                            @Override
                            public void onSuccess(List<Budget> result) {
                                if (!isAdded()) return;
                                Toast.makeText(requireContext(), "Đã cập nhật ngân sách.", Toast.LENGTH_SHORT).show();
                                loadBudgets();
                            }

                            @Override
                            public void onError(String error) {
                                showError("Không sửa được ngân sách: " + error);
                            }
                        });
                    }
                })
                .show();
    }

    private void confirmDeleteBudget(Budget budget) {
        if (!isAdded() || budget == null || budget.id == null) return;
        new AlertDialog.Builder(requireContext())
                .setTitle("Xóa ngân sách")
                .setMessage("Bạn chắc chắn muốn xóa hạn mức mục \"" + getCategoryName(budget.categoryId) + "\"?")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xóa", (d, w) -> repository.deleteBudget(budget.id, new ResultCallback<Void>() {
                    @Override
                    public void onSuccess(Void result) {
                        if (!isAdded()) return;
                        Toast.makeText(requireContext(), "Đã xóa ngân sách.", Toast.LENGTH_SHORT).show();
                        loadBudgets();
                    }

                    @Override
                    public void onError(String error) {
                        showError("Không xóa được ngân sách: " + error);
                    }
                }))
                .show();
    }

    // ==================== TAB 4: NHẮC NHỞ TỰ ĐỘNG (WORKMANAGER) ====================

    private void setupBuiltInReminders() {
        Context ctx = requireContext();
        int primary = ContextCompat.getColor(ctx, R.color.cw_primary);
        int outline = ContextCompat.getColor(ctx, R.color.cw_outline);

        boolean dailyOn = ReminderScheduler.isDailyReminderEnabled(ctx);
        int hour = ReminderScheduler.getDailyHour(ctx);
        int minute = ReminderScheduler.getDailyMinute(ctx);
        binding.tvDailyReminderTime.setText(String.format(Locale.getDefault(), "%02d:%02d mỗi tối (chạm để đổi giờ)", hour, minute));
        binding.switchDailyReminder.setChecked(dailyOn);
        binding.switchDailyReminder.setTrackTintList(ColorStateList.valueOf(dailyOn ? primary : outline));

        binding.llDailyReminderTime.setOnClickListener(v -> {
            int curH = ReminderScheduler.getDailyHour(requireContext());
            int curM = ReminderScheduler.getDailyMinute(requireContext());
            new TimePickerDialog(requireContext(), (view, selectedHour, selectedMinute) -> {
                boolean enabled = binding.switchDailyReminder.isChecked();
                ReminderScheduler.setDailyReminder(requireContext(), enabled, selectedHour, selectedMinute);
                binding.tvDailyReminderTime.setText(String.format(Locale.getDefault(),
                        "%02d:%02d mỗi tối (chạm để đổi giờ)", selectedHour, selectedMinute));
                Toast.makeText(requireContext(), "Đã cập nhật giờ nhắc hàng ngày.", Toast.LENGTH_SHORT).show();
            }, curH, curM, true).show();
        });

        binding.switchDailyReminder.setOnCheckedChangeListener((buttonView, isChecked) -> {
            binding.switchDailyReminder.setTrackTintList(ColorStateList.valueOf(isChecked ? primary : outline));
            if (isChecked) requestNotificationPermissionIfNeeded();
            ReminderScheduler.setDailyReminder(
                    requireContext(),
                    isChecked,
                    ReminderScheduler.getDailyHour(requireContext()),
                    ReminderScheduler.getDailyMinute(requireContext())
            );
            Toast.makeText(requireContext(),
                    isChecked ? "Đã bật nhắc ghi chép hàng ngày." : "Đã tắt nhắc ghi chép hàng ngày.",
                    Toast.LENGTH_SHORT).show();
        });

        boolean budgetAlertOn = ReminderScheduler.isBudgetAlertEnabled(ctx);
        binding.switchBudgetAlert.setChecked(budgetAlertOn);
        binding.switchBudgetAlert.setTrackTintList(ColorStateList.valueOf(budgetAlertOn ? primary : outline));
        binding.switchBudgetAlert.setOnCheckedChangeListener((buttonView, isChecked) -> {
            binding.switchBudgetAlert.setTrackTintList(ColorStateList.valueOf(isChecked ? primary : outline));
            if (isChecked) requestNotificationPermissionIfNeeded();
            ReminderScheduler.setBudgetAlertEnabled(requireContext(), isChecked);
        });
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    private void loadReminders() {
        if (repository == null || !isAdded() || binding == null) return;
        repository.getReminders(new ResultCallback<List<AnalyticsReminder>>() {
            @Override
            public void onSuccess(List<AnalyticsReminder> result) {
                if (!isAdded() || binding == null) return;
                reminders.clear();
                if (result != null) {
                    reminders.addAll(result);
                    for (AnalyticsReminder r : reminders) {
                        ReminderScheduler.scheduleUserReminder(requireContext(), r);
                    }
                }
                renderReminders();
            }

            @Override
            public void onError(String error) {
                showError("Không tải được nhắc nhở: " + error);
            }
        });
    }

    private void renderReminders() {
        if (binding == null || !isAdded()) return;
        AnalyticsReminderHelper.renderReminders(
                requireContext(),
                binding.reminderContainer,
                reminders,
                new AnalyticsReminderHelper.ReminderActionListener() {
                    @Override
                    public void onToggle(AnalyticsReminder reminder, boolean enabled) {
                        if (enabled) requestNotificationPermissionIfNeeded();
                        reminder.isEnabled = enabled;
                        if (enabled) {
                            ReminderScheduler.scheduleUserReminder(requireContext(), reminder);
                        } else {
                            ReminderScheduler.cancelUserReminder(requireContext(), reminder.id);
                        }
                        repository.updateReminderEnabled(reminder.id, enabled, new ResultCallback<List<AnalyticsReminder>>() {
                            @Override
                            public void onSuccess(List<AnalyticsReminder> result) {
                            }

                            @Override
                            public void onError(String error) {
                                showError("Không cập nhật được trạng thái: " + error);
                            }
                        });
                    }

                    @Override
                    public void onDelete(AnalyticsReminder reminder) {
                        ReminderScheduler.cancelUserReminder(requireContext(), reminder.id);
                        repository.deleteReminder(reminder.id, new ResultCallback<Void>() {
                            @Override
                            public void onSuccess(Void result) {
                                if (!isAdded()) return;
                                Toast.makeText(requireContext(), "Đã xóa nhắc nhở.", Toast.LENGTH_SHORT).show();
                                loadReminders();
                            }

                            @Override
                            public void onError(String error) {
                                showError("Không xóa được nhắc nhở: " + error);
                            }
                        });
                    }
                }
        );
    }

    private void showAddReminderDialog() {
        if (!isAdded()) return;
        Context ctx = requireContext();
        requestNotificationPermissionIfNeeded();

        LinearLayout layout = new LinearLayout(ctx);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        layout.setPadding(pad, pad, pad, pad);

        EditText titleInput = new EditText(ctx);
        titleInput.setHint("Tiêu đề (ví dụ: Đóng tiền phòng trọ)");

        Calendar defaultTime = Calendar.getInstance();
        defaultTime.add(Calendar.MINUTE, 5);
        final int[] pickedHour = {defaultTime.get(Calendar.HOUR_OF_DAY)};
        final int[] pickedMinute = {defaultTime.get(Calendar.MINUTE)};

        TextView tvTimePicker = new TextView(ctx);
        tvTimePicker.setText(String.format(Locale.getDefault(), "Giờ nhắc: %02d:%02d (chạm để chọn)", pickedHour[0], pickedMinute[0]));
        tvTimePicker.setTextColor(ContextCompat.getColor(ctx, R.color.cw_primary));
        tvTimePicker.setTextSize(14.5f);
        tvTimePicker.setTypeface(null, Typeface.BOLD);
        tvTimePicker.setPadding(0, dp(12), 0, dp(12));
        tvTimePicker.setOnClickListener(v -> new TimePickerDialog(ctx, (view, h, m) -> {
            pickedHour[0] = h;
            pickedMinute[0] = m;
            tvTimePicker.setText(String.format(Locale.getDefault(), "Giờ nhắc: %02d:%02d (chạm để chọn)", h, m));
        }, pickedHour[0], pickedMinute[0], true).show());

        EditText msgInput = new EditText(ctx);
        msgInput.setHint("Ghi chú (tùy chọn)");

        layout.addView(titleInput);
        layout.addView(tvTimePicker);
        layout.addView(msgInput);

        new AlertDialog.Builder(ctx)
                .setTitle("Thêm nhắc nhở mới")
                .setView(layout)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Lưu & Hẹn giờ", (dialog, which) -> {
                    String title = titleInput.getText().toString().trim();
                    String desc = msgInput.getText().toString().trim();
                    if (title.isEmpty()) {
                        showError("Vui lòng nhập tiêu đề nhắc nhở.");
                        return;
                    }

                    Calendar target = Calendar.getInstance();
                    target.set(Calendar.HOUR_OF_DAY, pickedHour[0]);
                    target.set(Calendar.MINUTE, pickedMinute[0]);
                    target.set(Calendar.SECOND, 0);
                    target.set(Calendar.MILLISECOND, 0);
                    if (!target.after(Calendar.getInstance())) {
                        target.add(Calendar.DAY_OF_YEAR, 1);
                    }

                    SimpleDateFormat isoFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US);
                    isoFormat.setTimeZone(TimeZone.getDefault());
                    String remindAt = isoFormat.format(target.getTime());

                    repository.createReminder(title, desc, remindAt, new ResultCallback<List<AnalyticsReminder>>() {
                        @Override
                        public void onSuccess(List<AnalyticsReminder> result) {
                            if (!isAdded()) return;
                            if (result != null && !result.isEmpty()) {
                                ReminderScheduler.scheduleUserReminder(requireContext(), result.get(0));
                            }
                            Toast.makeText(requireContext(), "Đã lưu và đặt lịch thông báo!", Toast.LENGTH_SHORT).show();
                            loadReminders();
                        }

                        @Override
                        public void onError(String error) {
                            showError("Không thêm được nhắc nhở: " + error);
                        }
                    });
                })
                .show();
    }

    // ==================== XUẤT BÁO CÁO CSV / PDF ====================

    private void showExportDialog() {
        if (!isAdded()) return;
        String[] options = {"Xuất báo cáo CSV (Excel UTF-8)", "Xuất báo cáo PDF (In ấn)"};
        new AlertDialog.Builder(requireContext())
                .setTitle("Xuất báo cáo tài chính")
                .setItems(options, (dialog, which) -> {
                    String stamp = new SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(new Date());
                    if (which == 0) {
                        csvLauncher.launch("CoWallet_BaoCao_" + stamp + ".csv");
                    } else {
                        pdfLauncher.launch("CoWallet_BaoCao_" + stamp + ".pdf");
                    }
                })
                .setNegativeButton("Đóng", null)
                .show();
    }

    private String csvEscape(String value) {
        if (value == null) return "";
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private void exportCsv(Uri uri) {
        if (!isAdded() || uri == null) return;
        try (OutputStream os = requireContext().getContentResolver().openOutputStream(uri);
             OutputStreamWriter writer = new OutputStreamWriter(os, StandardCharsets.UTF_8)) {
            if (os == null) {
                showError("Không mở được tệp để ghi.");
                return;
            }
            writer.write('\uFEFF');
            writer.write(csvEscape("BÁO CÁO TÀI CHÍNH COWALLET") + "\n");
            writer.write(csvEscape("Kỳ thống kê") + "," + csvEscape(AnalyticsDateHelper.getPeriodLabel(selectedPeriod)) + "\n\n");
            writer.write(csvEscape("Tổng thu") + "," + totalIncome + "\n");
            writer.write(csvEscape("Tổng chi") + "," + totalExpense + "\n");
            writer.write(csvEscape("Số dư ròng") + "," + (totalIncome - totalExpense) + "\n\n");
            writer.write(csvEscape("CHI TIÊU THEO DANH MỤC") + "\n");
            writer.write(csvEscape("Danh mục") + "," + csvEscape("Số tiền (VNĐ)") + "\n");
            for (Map.Entry<String, Long> entry : categoryTotals.entrySet()) {
                writer.write(csvEscape(getCategoryName(entry.getKey())) + "," + entry.getValue() + "\n");
            }
            if (!groupExpenses.isEmpty()) {
                writer.write("\n" + csvEscape("CHI TIÊU NHÓM") + "\n");
                writer.write(csvEscape("Khoản chi") + "," + csvEscape("Người ứng") + "," + csvEscape("Số tiền (VNĐ)") + "," + csvEscape("Ngày") + "\n");
                for (GroupExpense e : groupExpenses) {
                    if (e == null) continue;
                    writer.write(csvEscape(e.title) + "," + csvEscape(getMemberName(e.paidBy)) + "," + e.totalAmount + "," + csvEscape(formatDateShort(e.expenseDate)) + "\n");
                }
            }
            writer.flush();
            Toast.makeText(requireContext(), "Đã xuất báo cáo CSV thành công!", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            showError("Xuất CSV thất bại: " + e.getMessage());
        }
    }

    private void exportPdf(Uri uri) {
        if (!isAdded() || uri == null) return;
        PdfDocument document = new PdfDocument();
        try {
            Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            titlePaint.setColor(0xFFFF628B);
            titlePaint.setTextSize(20);
            titlePaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

            Paint headingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            headingPaint.setColor(0xFF1A2138);
            headingPaint.setTextSize(14);
            headingPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

            Paint bodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            bodyPaint.setColor(0xFF334155);
            bodyPaint.setTextSize(12);

            List<String> lines = new ArrayList<>();
            lines.add("Kỳ thống kê: " + AnalyticsDateHelper.getPeriodLabel(selectedPeriod));
            lines.add("Ngày xuất: " + new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(new Date()));
            lines.add(" ");
            lines.add("TỔNG QUAN CÁ NHÂN");
            lines.add("• Tổng thu: " + formatMoney(totalIncome));
            lines.add("• Tổng chi: " + formatMoney(totalExpense));
            lines.add("• Số dư ròng: " + formatMoney(totalIncome - totalExpense));
            lines.add(" ");
            lines.add("CHI TIÊU THEO DANH MỤC");
            if (categoryTotals.isEmpty()) {
                lines.add("• Chưa có dữ liệu chi tiêu.");
            } else {
                for (Map.Entry<String, Long> entry : categoryTotals.entrySet()) {
                    lines.add("• " + getCategoryName(entry.getKey()) + ": " + formatMoney(entry.getValue()));
                }
            }
            if (!groupExpenses.isEmpty()) {
                lines.add(" ");
                lines.add("CHI TIÊU NHÓM");
                for (GroupExpense e : groupExpenses) {
                    if (e == null) continue;
                    lines.add("• " + e.title + " (" + getMemberName(e.paidBy) + ") - " + formatMoney(e.totalAmount));
                }
            }

            int pageWidth = 595;
            int pageHeight = 842;
            int margin = 42;
            int pageNum = 1;
            PdfDocument.Page page = document.startPage(new PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create());
            Canvas canvas = page.getCanvas();
            int y = margin + 10;
            canvas.drawText("BÁO CÁO TÀI CHÍNH COWALLET", margin, y, titlePaint);
            y += 28;

            for (String line : lines) {
                if (y > pageHeight - margin) {
                    document.finishPage(page);
                    pageNum++;
                    page = document.startPage(new PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create());
                    canvas = page.getCanvas();
                    y = margin + 10;
                }
                boolean isSection = line.equals("TỔNG QUAN CÁ NHÂN") || line.equals("CHI TIÊU THEO DANH MỤC") || line.equals("CHI TIÊU NHÓM");
                canvas.drawText(line, margin, y, isSection ? headingPaint : bodyPaint);
                y += isSection ? 22 : 18;
            }
            document.finishPage(page);

            try (OutputStream os = requireContext().getContentResolver().openOutputStream(uri)) {
                if (os == null) {
                    showError("Không mở được tệp PDF để ghi.");
                    return;
                }
                document.writeTo(os);
            }
            Toast.makeText(requireContext(), "Đã xuất báo cáo PDF thành công!", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            showError("Xuất PDF thất bại: " + e.getMessage());
        } finally {
            document.close();
        }
    }

    // ==================== TIỆN ÍCH ====================

    private void addEmptyMessage(LinearLayout container, String msg) {
        TextView tv = new TextView(requireContext());
        tv.setText(msg);
        tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.cw_text_secondary));
        tv.setTextSize(13);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(12), dp(14), dp(12), dp(14));
        container.addView(tv);
    }

    private String formatDateShort(String isoDate) {
        Date d = ReminderScheduler.parseIsoDate(isoDate);
        if (d == null) return isoDate != null && isoDate.length() >= 10 ? isoDate.substring(0, 10) : "";
        return new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(d);
    }

    private String formatMoney(long amount) {
        DecimalFormat formatter = new DecimalFormat("#,###");
        return formatter.format(Math.abs(amount)).replace(",", ".") + " đ";
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void showError(String message) {
        if (!isAdded()) return;
        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
    }
}
