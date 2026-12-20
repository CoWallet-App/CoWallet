package com.ptuddd.cowallet.analytics.personal_chart;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;

import com.ptuddd.cowallet.core.model.Budget;
import com.ptuddd.cowallet.core.model.Category;
import com.ptuddd.cowallet.core.model.Transaction;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.databinding.FragmentAnalyticsPersonalBinding;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedWriter;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AnalyticsFragment extends Fragment {

    private FragmentAnalyticsPersonalBinding binding;
    private AnalyticsRepository analyticsRepository;

    private final int PINK = Color.rgb(240, 98, 139);
    private final int BLUE = Color.rgb(79, 140, 230);
    private final int ORANGE = Color.rgb(255, 183, 77);
    private final int GREEN = Color.rgb(76, 175, 120);
    private final int DARK = Color.rgb(45, 50, 65);
    private final int GRAY = Color.rgb(125, 130, 145);

    private String currentTab = "personal";
    private String currentPeriod = "month";
    private String exportFormat = "csv";

    private ActivityResultLauncher<Intent> createFileLauncher;

    private long totalIncome;
    private long totalExpense;
    private long balance;

    private final List<Transaction> transactionList = new ArrayList<>();
    private final List<Category> categoryList = new ArrayList<>();

    private final Map<String, String> categoryNames = new HashMap<>();
    private final Map<String, Long> expenseByCategory = new HashMap<>();

    private final String[] monthLabels = {
            "T1", "T2", "T3", "T4", "T5", "T6"
    };

    // Dữ liệu nhóm hiện vẫn là dữ liệu demo.
    // Chưa sử dụng làm báo cáo nhóm thực tế.
    private final float[] monthIncome = {
            5000000f, 6000000f, 7000000f,
            5500000f, 8000000f, 7500000f
    };

    private final float[] monthExpense = {
            3000000f, 4000000f, 4500000f,
            3500000f, 5000000f, 4200000f
    };

    private final ArrayList<BudgetItem> budgets = new ArrayList<>();
    private final ArrayList<ReminderItem> reminders = new ArrayList<>();

    private static class BudgetItem {
        String id;
        String categoryId;
        String category;
        String monthKey;
        long limit;
        long spent;

        BudgetItem(
                String id,
                String categoryId,
                String category,
                String monthKey,
                long limit,
                long spent
        ) {
            this.id = id;
            this.categoryId = categoryId;
            this.category = category;
            this.monthKey = monthKey;
            this.limit = limit;
            this.spent = spent;
        }
    }

    private static class ReminderItem {
        String title;
        long time;

        ReminderItem(String title, long time) {
            this.title = title;
            this.time = time;
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        createFileLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == android.app.Activity.RESULT_OK
                            && result.getData() != null) {

                        Uri uri = result.getData().getData();

                        if (uri != null) {
                            if ("csv".equals(exportFormat)) {
                                exportCsv(uri);
                            } else {
                                exportPdf(uri);
                            }
                        }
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
        binding = FragmentAnalyticsPersonalBinding.inflate(
                inflater, container, false
        );

        analyticsRepository = new AnalyticsRepository(requireContext());

        loadReminders();

        setupTabs();
        setupPeriods();
        setupExport();

        // M4 chỉ đọc ngân sách từ Supabase.
        // M2 phụ trách tạo, sửa và xóa ngân sách.
        binding.btnAddBudget.setVisibility(View.GONE);

        binding.btnAddReminder.setOnClickListener(
                v -> showReminderDialog()
        );

        loadCategoriesFromSupabase();

        renderReminders();
        showDueReminderMessage();

        return binding.getRoot();
    }

    // ==================== SUPABASE ====================

    private void loadCategoriesFromSupabase() {
        analyticsRepository.getCategories(
                new ResultCallback<List<Category>>() {
                    @Override
                    public void onSuccess(List<Category> data) {
                        if (!isAdded() || binding == null) return;

                        categoryList.clear();

                        if (data != null) {
                            categoryList.addAll(data);
                        }

                        categoryNames.clear();

                        for (Category category : categoryList) {
                            if (category.id != null && category.name != null) {
                                categoryNames.put(
                                        category.id,
                                        category.name
                                );
                            }
                        }

                        // Chỉ tải ngân sách sau khi đã tải danh mục.
                        loadBudgetsFromSupabase();

                        updateReport();
                    }

                    @Override
                    public void onError(String message) {
                        if (!isAdded() || binding == null) return;

                        showMessage(
                                "Không tải được danh mục: " + message
                        );

                        // Vẫn thử tải ngân sách.
                        loadBudgetsFromSupabase();
                        updateReport();
                    }
                }
        );
    }

    private void loadPersonalTransactions() {
        String[] range = getCurrentDateRange();

        analyticsRepository.getTransactionsByRange(
                range[0],
                range[1],
                new ResultCallback<List<Transaction>>() {
                    @Override
                    public void onSuccess(List<Transaction> data) {
                        if (!isAdded() || binding == null) return;

                        transactionList.clear();

                        if (data != null) {
                            transactionList.addAll(data);
                        }

                        calculatePersonalReport();

                        binding.txtTotalIncome.setText(
                                formatMoney(totalIncome)
                        );

                        binding.txtTotalExpense.setText(
                                formatMoney(totalExpense)
                        );

                        binding.txtBalance.setText(
                                formatMoney(balance)
                        );

                        setupPieChart();
                        setupBarChart();
                    }

                    @Override
                    public void onError(String message) {
                        if (!isAdded() || binding == null) return;

                        transactionList.clear();
                        expenseByCategory.clear();

                        totalIncome = 0;
                        totalExpense = 0;
                        balance = 0;

                        binding.txtTotalIncome.setText(formatMoney(0));
                        binding.txtTotalExpense.setText(formatMoney(0));
                        binding.txtBalance.setText(formatMoney(0));

                        setupPieChart();
                        setupBarChart();

                        showMessage(
                                "Không tải được giao dịch: " + message
                        );
                    }
                }
        );
    }

    private void calculatePersonalReport() {
        totalIncome = 0;
        totalExpense = 0;
        expenseByCategory.clear();

        for (Transaction transaction : transactionList) {
            if (transaction.type == null) continue;

            if ("INCOME".equalsIgnoreCase(transaction.type)) {
                totalIncome += transaction.amount;

            } else if ("EXPENSE".equalsIgnoreCase(transaction.type)) {
                totalExpense += transaction.amount;

                String categoryId = transaction.categoryId;

                if (categoryId == null || categoryId.isEmpty()) {
                    categoryId = "other";
                }

                long oldValue = expenseByCategory.containsKey(categoryId)
                        ? expenseByCategory.get(categoryId) : 0L;

                expenseByCategory.put(
                        categoryId,
                        oldValue + transaction.amount
                );
            }
        }

        balance = totalIncome - totalExpense;
    }

    // ==================== KHOẢNG THỜI GIAN ====================

    private String[] getCurrentDateRange() {
        Calendar start = Calendar.getInstance();
        Calendar end = Calendar.getInstance();

        if ("week".equals(currentPeriod)) {
            int day = start.get(Calendar.DAY_OF_WEEK);
            int difference = day == Calendar.SUNDAY
                    ? -6 : Calendar.MONDAY - day;

            start.add(Calendar.DAY_OF_MONTH, difference);
            start.set(Calendar.HOUR_OF_DAY, 0);
            start.set(Calendar.MINUTE, 0);
            start.set(Calendar.SECOND, 0);
            start.set(Calendar.MILLISECOND, 0);

            end.setTime(start.getTime());
            end.add(Calendar.DAY_OF_MONTH, 6);
            end.set(Calendar.HOUR_OF_DAY, 23);
            end.set(Calendar.MINUTE, 59);
            end.set(Calendar.SECOND, 59);

        } else if ("year".equals(currentPeriod)) {
            start.set(Calendar.DAY_OF_YEAR, 1);
            start.set(Calendar.HOUR_OF_DAY, 0);
            start.set(Calendar.MINUTE, 0);
            start.set(Calendar.SECOND, 0);

            end.set(Calendar.MONTH, Calendar.DECEMBER);
            end.set(Calendar.DAY_OF_MONTH, 31);
            end.set(Calendar.HOUR_OF_DAY, 23);
            end.set(Calendar.MINUTE, 59);
            end.set(Calendar.SECOND, 59);

        } else {
            start.set(Calendar.DAY_OF_MONTH, 1);
            start.set(Calendar.HOUR_OF_DAY, 0);
            start.set(Calendar.MINUTE, 0);
            start.set(Calendar.SECOND, 0);

            end.set(Calendar.DAY_OF_MONTH,
                    end.getActualMaximum(Calendar.DAY_OF_MONTH));

            end.set(Calendar.HOUR_OF_DAY, 23);
            end.set(Calendar.MINUTE, 59);
            end.set(Calendar.SECOND, 59);
        }

        SimpleDateFormat sdf = new SimpleDateFormat(
                "yyyy-MM-dd'T'HH:mm:ssXXX",
                Locale.US
        );

        return new String[]{
                sdf.format(start.getTime()),
                sdf.format(end.getTime())
        };
    }

    private String[] getCurrentMonthDateRange() {
        Calendar start = Calendar.getInstance();
        Calendar end = Calendar.getInstance();

        start.set(Calendar.DAY_OF_MONTH, 1);
        start.set(Calendar.HOUR_OF_DAY, 0);
        start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0);
        start.set(Calendar.MILLISECOND, 0);

        end.set(Calendar.DAY_OF_MONTH,
                end.getActualMaximum(Calendar.DAY_OF_MONTH));

        end.set(Calendar.HOUR_OF_DAY, 23);
        end.set(Calendar.MINUTE, 59);
        end.set(Calendar.SECOND, 59);
        end.set(Calendar.MILLISECOND, 999);

        SimpleDateFormat sdf = new SimpleDateFormat(
                "yyyy-MM-dd'T'HH:mm:ssXXX",
                Locale.US
        );

        return new String[]{
                sdf.format(start.getTime()),
                sdf.format(end.getTime())
        };
    }

    // ==================== NGÂN SÁCH SUPABASE ====================

    private void loadBudgetsFromSupabase() {
        if (binding == null) return;

        budgets.clear();

        binding.layoutBudgetList.removeAllViews();
        binding.txtBudgetSummary.setText("Đang tải ngân sách...");

        analyticsRepository.getBudgets(
                new ResultCallback<List<Budget>>() {
                    @Override
                    public void onSuccess(List<Budget> data) {
                        if (!isAdded() || binding == null) return;

                        String currentMonth = new SimpleDateFormat(
                                "yyyy-MM",
                                Locale.US
                        ).format(new Date());

                        List<Budget> currentBudgets = new ArrayList<>();

                        if (data != null) {
                            for (Budget budget : data) {
                                if (budget.monthKey != null
                                        && budget.monthKey.equals(currentMonth)) {
                                    currentBudgets.add(budget);
                                }
                            }
                        }

                        if (currentBudgets.isEmpty()) {
                            budgets.clear();
                            renderBudgets();
                            return;
                        }

                        loadBudgetSpending(currentBudgets);
                    }

                    @Override
                    public void onError(String message) {
                        if (!isAdded() || binding == null) return;

                        budgets.clear();
                        renderBudgets();

                        showMessage(
                                "Không tải được ngân sách: " + message
                        );
                    }
                }
        );
    }

    private void loadBudgetSpending(List<Budget> currentBudgets) {
        String[] range = getCurrentMonthDateRange();

        analyticsRepository.getTransactionsByRange(
                range[0],
                range[1],
                new ResultCallback<List<Transaction>>() {
                    @Override
                    public void onSuccess(List<Transaction> transactions) {
                        if (!isAdded() || binding == null) return;

                        Map<String, Long> spentByCategory = new HashMap<>();

                        if (transactions != null) {
                            for (Transaction transaction : transactions) {
                                if (transaction.type == null
                                        || !"EXPENSE".equalsIgnoreCase(
                                        transaction.type)) {
                                    continue;
                                }

                                if (transaction.categoryId == null) {
                                    continue;
                                }

                                long oldValue = spentByCategory.containsKey(
                                        transaction.categoryId
                                ) ? spentByCategory.get(
                                        transaction.categoryId
                                ) : 0L;

                                spentByCategory.put(
                                        transaction.categoryId,
                                        oldValue + transaction.amount
                                );
                            }
                        }

                        budgets.clear();

                        for (Budget budget : currentBudgets) {
                            String categoryName =
                                    categoryNames.get(budget.categoryId);

                            if (categoryName == null) {
                                categoryName = "Danh mục khác";
                            }

                            long spent = spentByCategory.containsKey(
                                    budget.categoryId
                            ) ? spentByCategory.get(
                                    budget.categoryId
                            ) : 0L;

                            budgets.add(new BudgetItem(
                                    budget.id,
                                    budget.categoryId,
                                    categoryName,
                                    budget.monthKey,
                                    budget.limitAmount,
                                    spent
                            ));
                        }

                        renderBudgets();
                    }

                    @Override
                    public void onError(String message) {
                        if (!isAdded() || binding == null) return;

                        budgets.clear();
                        renderBudgets();

                        showMessage(
                                "Không tính được chi tiêu ngân sách: " + message
                        );
                    }
                }
        );
    }

    private void renderBudgets() {
        if (binding == null) return;

        binding.layoutBudgetList.removeAllViews();

        if (budgets.isEmpty()) {
            TextView empty = new TextView(requireContext());

            empty.setText(
                    "Tháng này chưa có ngân sách.\n"
                            + "Ngân sách sẽ xuất hiện tại đây sau khi "
                            + "được tạo trong chức năng quản lý ngân sách."
            );

            empty.setTextColor(GRAY);
            empty.setTextSize(14);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(12), dp(24), dp(12), dp(24));

            binding.layoutBudgetList.addView(empty);

            binding.txtBudgetSummary.setText(
                    "Chưa có ngân sách tháng này"
            );

            return;
        }

        long totalLimit = 0;
        long totalSpent = 0;

        for (BudgetItem item : budgets) {
            totalLimit += item.limit;
            totalSpent += item.spent;

            binding.layoutBudgetList.addView(
                    createBudgetCard(item)
            );
        }

        binding.txtBudgetSummary.setText(
                "Đã chi " + formatMoney(totalSpent)
                        + " / Hạn mức " + formatMoney(totalLimit)
        );
    }

    private View createBudgetCard(BudgetItem item) {
        LinearLayout card = new LinearLayout(requireContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setBackgroundColor(Color.WHITE);
        card.setElevation(dp(2));

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        cardParams.setMargins(0, dp(8), 0, dp(4));
        card.setLayoutParams(cardParams);

        TextView name = new TextView(requireContext());
        name.setText(item.category);
        name.setTextColor(DARK);
        name.setTextSize(15);
        name.setTypeface(null, Typeface.BOLD);

        card.addView(name);

        TextView money = new TextView(requireContext());
        money.setText(
                formatMoney(item.spent)
                        + " / "
                        + formatMoney(item.limit)
        );

        money.setTextColor(GRAY);
        money.setTextSize(13);

        LinearLayout.LayoutParams moneyParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        moneyParams.topMargin = dp(6);
        card.addView(money, moneyParams);

        int percent = item.limit <= 0
                ? 0
                : (int) Math.min(100, item.spent * 100 / item.limit);

        ProgressBar progress = new ProgressBar(
                requireContext(),
                null,
                android.R.attr.progressBarStyleHorizontal
        );

        progress.setMax(100);
        progress.setProgress(percent);

        LinearLayout.LayoutParams progressParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(9)
                );

        progressParams.topMargin = dp(8);
        card.addView(progress, progressParams);

        TextView status = new TextView(requireContext());

        status.setText(
                percent >= 100
                        ? "Đã vượt hạn mức!"
                        : percent >= 80
                          ? "Sắp chạm hạn mức (" + percent + "%)"
                          : "Đã sử dụng " + percent + "% ngân sách"
        );

        status.setTextColor(
                percent >= 100
                        ? Color.RED
                        : percent >= 80
                          ? 0xFFB7791F
                          : GREEN
        );

        status.setTextSize(12);

        LinearLayout.LayoutParams statusParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        statusParams.topMargin = dp(5);
        card.addView(status, statusParams);

        return card;
    }

    // ==================== TAB ====================

    private void setupTabs() {
        binding.tabPersonal.setOnClickListener(
                v -> selectTab("personal")
        );

        binding.tabGroup.setOnClickListener(
                v -> selectTab("group")
        );

        binding.tabBudget.setOnClickListener(
                v -> selectTab("budget")
        );

        binding.tabReminder.setOnClickListener(
                v -> selectTab("reminder")
        );

        selectTab(currentTab);
    }

    private void selectTab(String tab) {
        currentTab = tab;
        updateTabs();

        boolean report = "personal".equals(tab)
                || "group".equals(tab);

        binding.layoutPeriodSelector.setVisibility(
                report ? View.VISIBLE : View.GONE
        );

        binding.txtPeriod.setVisibility(
                report ? View.VISIBLE : View.GONE
        );

        binding.reportContent.setVisibility(
                report ? View.VISIBLE : View.GONE
        );

        binding.budgetContent.setVisibility(
                "budget".equals(tab) ? View.VISIBLE : View.GONE
        );

        binding.reminderContent.setVisibility(
                "reminder".equals(tab) ? View.VISIBLE : View.GONE
        );

        binding.btnExportReport.setVisibility(
                report || "budget".equals(tab)
                        ? View.VISIBLE : View.GONE
        );

        if (report) {
            updateReport();
        }

        if ("budget".equals(tab)) {
            renderBudgets();
        }

        if ("reminder".equals(tab)) {
            renderReminders();
        }
    }

    private void updateTabs() {
        setTabStyle(
                binding.tabPersonal,
                "personal".equals(currentTab)
        );

        setTabStyle(
                binding.tabGroup,
                "group".equals(currentTab)
        );

        setTabStyle(
                binding.tabBudget,
                "budget".equals(currentTab)
        );

        setTabStyle(
                binding.tabReminder,
                "reminder".equals(currentTab)
        );
    }

    private void setTabStyle(TextView view, boolean selected) {
        view.setBackgroundColor(
                selected ? PINK : Color.LTGRAY
        );

        view.setTextColor(
                selected ? Color.WHITE : Color.BLACK
        );

        view.setTypeface(
                null,
                selected ? Typeface.BOLD : Typeface.NORMAL
        );
    }

    // ==================== THỜI GIAN ====================

    private void setupPeriods() {
        binding.btnWeek.setOnClickListener(
                v -> changePeriod("week")
        );

        binding.btnMonth.setOnClickListener(
                v -> changePeriod("month")
        );

        binding.btnYear.setOnClickListener(
                v -> changePeriod("year")
        );

        updatePeriods();
    }

    private void changePeriod(String period) {
        currentPeriod = period;
        updatePeriods();
        updateReport();
    }

    private void updatePeriods() {
        setPeriodStyle(
                binding.btnWeek,
                "week".equals(currentPeriod)
        );

        setPeriodStyle(
                binding.btnMonth,
                "month".equals(currentPeriod)
        );

        setPeriodStyle(
                binding.btnYear,
                "year".equals(currentPeriod)
        );
    }

    private void setPeriodStyle(TextView view, boolean selected) {
        view.setBackgroundColor(
                selected ? PINK : Color.LTGRAY
        );

        view.setTextColor(
                selected ? Color.WHITE : Color.BLACK
        );

        view.setTypeface(
                null,
                selected ? Typeface.BOLD : Typeface.NORMAL
        );
    }

    private void updatePeriodTitle() {
        Calendar calendar = Calendar.getInstance();

        if ("week".equals(currentPeriod)) {
            binding.txtPeriod.setText(
                    "Tuần "
                            + calendar.get(Calendar.WEEK_OF_YEAR)
                            + "/"
                            + calendar.get(Calendar.YEAR)
            );

        } else if ("month".equals(currentPeriod)) {
            SimpleDateFormat sdf = new SimpleDateFormat(
                    "'Tháng' MM/yyyy",
                    new Locale("vi", "VN")
            );

            binding.txtPeriod.setText(
                    sdf.format(calendar.getTime())
            );

        } else {
            binding.txtPeriod.setText(
                    "Năm " + calendar.get(Calendar.YEAR)
            );
        }
    }

    // ==================== BÁO CÁO ====================

    private void updateReport() {
        if (binding == null) return;

        updatePeriodTitle();

        if ("personal".equals(currentTab)) {
            loadPersonalTransactions();
        } else {
            updateDemoGroupReport();
        }
    }

    // Phần báo cáo nhóm vẫn là demo, chưa kết nối dữ liệu nhóm thật.
    private void updateDemoGroupReport() {
        if ("week".equals(currentPeriod)) {
            totalIncome = 8500000;
            totalExpense = 5100000;

        } else if ("year".equals(currentPeriod)) {
            totalIncome = 320000000;
            totalExpense = 198000000;

        } else {
            totalIncome = 28500000;
            totalExpense = 17400000;
        }

        balance = totalIncome - totalExpense;

        binding.txtTotalIncome.setText(formatMoney(totalIncome));
        binding.txtTotalExpense.setText(formatMoney(totalExpense));
        binding.txtBalance.setText(formatMoney(balance));

        setupPieChart();
        setupBarChart();
    }

    private String formatMoney(long money) {
        return String.format(
                Locale.US,
                "%,dđ",
                money
        ).replace(",", ".");
    }

    // ==================== BIỂU ĐỒ TRÒN ====================

    private void setupPieChart() {
        if (binding == null) return;

        ArrayList<PieEntry> entries = new ArrayList<>();

        if ("group".equals(currentTab)) {
            entries.add(new PieEntry(4500000f, "Ăn uống"));
            entries.add(new PieEntry(3000000f, "Mua sắm"));
            entries.add(new PieEntry(1500000f, "Di chuyển"));
            entries.add(new PieEntry(1000000f, "Giải trí"));

        } else {
            for (Map.Entry<String, Long> item :
                    expenseByCategory.entrySet()) {

                String categoryName =
                        categoryNames.get(item.getKey());

                if (categoryName == null) {
                    categoryName = "Danh mục khác";
                }

                if (item.getValue() > 0) {
                    entries.add(new PieEntry(
                            item.getValue().floatValue(),
                            categoryName
                    ));
                }
            }
        }

        PieChart chart = binding.pieChart;

        if (entries.isEmpty()) {
            chart.clear();
            chart.setNoDataText("Chưa có dữ liệu chi tiêu");
            chart.invalidate();

            binding.txtTopCategory.setText(
                    "Chưa có dữ liệu danh mục"
            );

            return;
        }

        PieDataSet dataSet = new PieDataSet(
                entries,
                "Chi tiêu theo danh mục"
        );

        dataSet.setColors(
                PINK,
                BLUE,
                ORANGE,
                GREEN,
                Color.MAGENTA,
                Color.CYAN
        );

        dataSet.setValueTextSize(11f);
        dataSet.setValueTextColor(Color.WHITE);
        dataSet.setSliceSpace(2f);

        chart.setData(new PieData(dataSet));
        chart.setUsePercentValues(false);
        chart.setDrawHoleEnabled(true);
        chart.setHoleRadius(45f);
        chart.setTransparentCircleRadius(50f);
        chart.setCenterText("Chi tiêu");
        chart.setCenterTextSize(15f);
        chart.setEntryLabelTextSize(10f);
        chart.getDescription().setEnabled(false);
        chart.getLegend().setWordWrapEnabled(true);
        chart.animateY(500);
        chart.invalidate();

        String topCategory = "";
        long maxValue = -1;

        for (Map.Entry<String, Long> item :
                expenseByCategory.entrySet()) {

            if (item.getValue() > maxValue) {
                maxValue = item.getValue();
                topCategory = categoryNames.get(item.getKey());

                if (topCategory == null) {
                    topCategory = "Danh mục khác";
                }
            }
        }

        if ("group".equals(currentTab)) {
            binding.txtTopCategory.setText(
                    "Ăn uống • Mua sắm • Di chuyển • Giải trí"
            );
        } else {
            binding.txtTopCategory.setText(
                    "Chi tiêu nhiều nhất: "
                            + topCategory
                            + (maxValue >= 0
                            ? " - " + formatMoney(maxValue)
                            : "")
            );
        }
    }

    // ==================== BIỂU ĐỒ CỘT ====================

    private void setupBarChart() {
        if (binding == null) return;

        String[] labels;
        float[] incomes;
        float[] expenses;

        if ("week".equals(currentPeriod)) {
            labels = new String[]{
                    "T2", "T3", "T4", "T5", "T6", "T7", "CN"
            };

            incomes = new float[7];
            expenses = new float[7];

            if ("personal".equals(currentTab)) {
                for (Transaction transaction : transactionList) {
                    int index = getWeekDayIndex(
                            transaction.transactionDate
                    );

                    if (index < 0 || index >= 7) continue;

                    if ("INCOME".equalsIgnoreCase(transaction.type)) {
                        incomes[index] += transaction.amount;

                    } else if ("EXPENSE".equalsIgnoreCase(transaction.type)) {
                        expenses[index] += transaction.amount;
                    }
                }

            } else {
                incomes = new float[]{
                        400000, 500000, 600000, 450000,
                        700000, 550000, 650000
                };

                expenses = new float[]{
                        200000, 250000, 300000, 150000,
                        250000, 100000, 200000
                };
            }

        } else if ("year".equals(currentPeriod)) {
            labels = new String[]{
                    "T1", "T2", "T3", "T4", "T5", "T6",
                    "T7", "T8", "T9", "T10", "T11", "T12"
            };

            incomes = new float[12];
            expenses = new float[12];

            if ("personal".equals(currentTab)) {
                for (Transaction transaction : transactionList) {
                    int index = getMonthIndex(
                            transaction.transactionDate
                    );

                    if (index < 0 || index >= 12) continue;

                    if ("INCOME".equalsIgnoreCase(transaction.type)) {
                        incomes[index] += transaction.amount;

                    } else if ("EXPENSE".equalsIgnoreCase(transaction.type)) {
                        expenses[index] += transaction.amount;
                    }
                }

            } else {
                incomes = new float[]{
                        10000000, 11000000, 12000000, 11500000,
                        13000000, 12500000, 12000000, 14000000,
                        13500000, 15000000, 14500000, 16000000
                };

                expenses = new float[]{
                        4000000, 4500000, 5000000, 4800000,
                        5500000, 5200000, 5000000, 6000000,
                        5800000, 6500000, 6200000, 7000000
                };
            }

        } else {
            labels = monthLabels;
            incomes = new float[6];
            expenses = new float[6];

            if ("personal".equals(currentTab)) {
                for (Transaction transaction : transactionList) {
                    int index = getMonthWeekIndex(
                            transaction.transactionDate
                    );

                    if (index < 0 || index >= 6) continue;

                    if ("INCOME".equalsIgnoreCase(transaction.type)) {
                        incomes[index] += transaction.amount;

                    } else if ("EXPENSE".equalsIgnoreCase(transaction.type)) {
                        expenses[index] += transaction.amount;
                    }
                }

            } else {
                incomes = monthIncome.clone();
                expenses = monthExpense.clone();
            }
        }

        ArrayList<BarEntry> entries = new ArrayList<>();

        for (int i = 0; i < labels.length; i++) {
            entries.add(new BarEntry(
                    i,
                    new float[]{
                            incomes[i],
                            expenses[i]
                    }
            ));
        }

        BarDataSet dataSet = new BarDataSet(
                entries,
                "Thu nhập / Chi tiêu"
        );

        dataSet.setColors(BLUE, PINK);
        dataSet.setStackLabels(
                new String[]{"Thu nhập", "Chi tiêu"}
        );

        dataSet.setValueTextSize(0f);

        BarChart chart = binding.barChart;
        BarData data = new BarData(dataSet);

        data.setBarWidth(0.55f);

        chart.setData(data);
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(true);
        chart.getAxisRight().setEnabled(false);

        XAxis xAxis = chart.getXAxis();

        xAxis.setValueFormatter(
                new IndexAxisValueFormatter(Arrays.asList(labels))
        );

        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setDrawGridLines(false);
        xAxis.setLabelCount(labels.length);

        chart.getAxisLeft().setAxisMinimum(0f);
        chart.getAxisLeft().setGranularityEnabled(true);

        chart.setFitBars(true);
        chart.animateY(500);
        chart.invalidate();
    }

    private int getWeekDayIndex(String date) {
        try {
            if (date == null || date.length() < 10) {
                return -1;
            }

            SimpleDateFormat sdf = new SimpleDateFormat(
                    "yyyy-MM-dd",
                    Locale.US
            );

            Date parsed = sdf.parse(date.substring(0, 10));

            if (parsed == null) return -1;

            Calendar calendar = Calendar.getInstance();
            calendar.setTime(parsed);

            int day = calendar.get(Calendar.DAY_OF_WEEK);

            return day == Calendar.SUNDAY ? 6 : day - 2;

        } catch (Exception e) {
            return -1;
        }
    }

    private int getMonthIndex(String date) {
        try {
            if (date == null || date.length() < 7) {
                return -1;
            }

            return Integer.parseInt(
                    date.substring(5, 7)
            ) - 1;

        } catch (Exception e) {
            return -1;
        }
    }

    private int getMonthWeekIndex(String date) {
        try {
            if (date == null || date.length() < 10) {
                return -1;
            }

            int day = Integer.parseInt(
                    date.substring(8, 10)
            );

            return Math.min(5, (day - 1) / 5);

        } catch (Exception e) {
            return -1;
        }
    }

    // ==================== NHẮC NHỞ ====================

    private void loadReminders() {
        reminders.clear();

        String saved = requireContext()
                .getSharedPreferences("cowallet_m4", 0)
                .getString("reminders", null);

        if (saved == null) return;

        try {
            JSONArray array = new JSONArray(saved);

            for (int i = 0; i < array.length(); i++) {
                JSONObject item = array.getJSONObject(i);

                reminders.add(new ReminderItem(
                        item.getString("title"),
                        item.getLong("time")
                ));
            }

        } catch (Exception ignored) {
            reminders.clear();
        }
    }

    private void saveReminders() {
        JSONArray array = new JSONArray();

        try {
            for (ReminderItem item : reminders) {
                JSONObject object = new JSONObject();

                object.put("title", item.title);
                object.put("time", item.time);

                array.put(object);
            }

            requireContext()
                    .getSharedPreferences("cowallet_m4", 0)
                    .edit()
                    .putString("reminders", array.toString())
                    .apply();

        } catch (Exception e) {
            showMessage("Không lưu được nhắc nhở");
        }
    }

    private void showReminderDialog() {
        EditText titleInput = new EditText(requireContext());
        titleInput.setHint("Ví dụ: Thanh toán tiền điện");

        Calendar selected = Calendar.getInstance();
        selected.add(Calendar.DAY_OF_MONTH, 1);

        TextView dateText = new TextView(requireContext());

        dateText.setTextSize(14);
        dateText.setTextColor(DARK);
        dateText.setPadding(0, dp(12), 0, dp(12));

        dateText.setText(
                formatDate(selected.getTimeInMillis())
        );

        Button chooseDate = new Button(requireContext());
        chooseDate.setText("CHỌN NGÀY / GIỜ");

        chooseDate.setOnClickListener(v -> {
            DatePickerDialog datePicker = new DatePickerDialog(
                    requireContext(),
                    (view, year, month, day) -> {
                        selected.set(Calendar.YEAR, year);
                        selected.set(Calendar.MONTH, month);
                        selected.set(Calendar.DAY_OF_MONTH, day);

                        new TimePickerDialog(
                                requireContext(),
                                (timeView, hour, minute) -> {
                                    selected.set(Calendar.HOUR_OF_DAY, hour);
                                    selected.set(Calendar.MINUTE, minute);
                                    selected.set(Calendar.SECOND, 0);

                                    dateText.setText(
                                            formatDate(
                                                    selected.getTimeInMillis()
                                            )
                                    );
                                },
                                selected.get(Calendar.HOUR_OF_DAY),
                                selected.get(Calendar.MINUTE),
                                true
                        ).show();
                    },
                    selected.get(Calendar.YEAR),
                    selected.get(Calendar.MONTH),
                    selected.get(Calendar.DAY_OF_MONTH)
            );

            datePicker.show();
        });

        LinearLayout form = new LinearLayout(requireContext());

        form.setPadding(dp(20), dp(8), dp(20), 0);
        form.setOrientation(LinearLayout.VERTICAL);

        form.addView(titleInput);
        form.addView(dateText);
        form.addView(chooseDate);

        new AlertDialog.Builder(requireContext())
                .setTitle("Tạo nhắc nhở")
                .setView(form)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Lưu", (dialog, which) -> {
                    String title = titleInput.getText()
                            .toString()
                            .trim();

                    if (title.isEmpty()) {
                        showMessage("Hãy nhập nội dung nhắc nhở");
                        return;
                    }

                    if (selected.getTimeInMillis()
                            <= System.currentTimeMillis()) {

                        showMessage(
                                "Thời gian nhắc nhở phải ở tương lai"
                        );

                        return;
                    }

                    reminders.add(new ReminderItem(
                            title,
                            selected.getTimeInMillis()
                    ));

                    saveReminders();
                    renderReminders();

                    showMessage(
                            "Đã lưu nhắc nhở trên thiết bị"
                    );
                })
                .show();
    }

    private void renderReminders() {
        if (binding == null) return;

        binding.layoutReminderList.removeAllViews();

        if (reminders.isEmpty()) {
            TextView empty = new TextView(requireContext());

            empty.setText(
                    "Chưa có nhắc nhở nào. "
                            + "Nhấn “Tạo nhắc nhở” để thêm."
            );

            empty.setTextColor(GRAY);
            empty.setTextSize(14);
            empty.setPadding(0, dp(18), 0, dp(18));

            binding.layoutReminderList.addView(empty);
            return;
        }

        reminders.sort(
                (a, b) -> Long.compare(a.time, b.time)
        );

        for (ReminderItem item :
                new ArrayList<>(reminders)) {

            LinearLayout card = new LinearLayout(requireContext());

            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(14), dp(12), dp(14), dp(12));
            card.setBackgroundColor(Color.WHITE);
            card.setElevation(dp(2));

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    );

            params.setMargins(0, dp(8), 0, dp(4));
            card.setLayoutParams(params);

            TextView title = new TextView(requireContext());

            title.setText(item.title);
            title.setTextColor(DARK);
            title.setTextSize(15);
            title.setTypeface(null, Typeface.BOLD);

            TextView time = new TextView(requireContext());

            time.setText(formatDate(item.time));
            time.setTextColor(GRAY);
            time.setTextSize(13);
            time.setPadding(0, dp(5), 0, 0);

            Button delete = new Button(requireContext());
            delete.setText("XÓA NHẮC NHỞ");

            delete.setOnClickListener(v ->
                    new AlertDialog.Builder(requireContext())
                            .setTitle("Xóa nhắc nhở?")
                            .setMessage(item.title)
                            .setNegativeButton("Hủy", null)
                            .setPositiveButton("Xóa", (d, w) -> {
                                reminders.remove(item);
                                saveReminders();
                                renderReminders();
                            })
                            .show()
            );

            card.addView(title);
            card.addView(time);
            card.addView(delete);

            binding.layoutReminderList.addView(card);
        }
    }

    private void showDueReminderMessage() {
        long now = System.currentTimeMillis();

        for (ReminderItem item : reminders) {
            if (item.time <= now
                    && item.time > now - 24L * 60L * 60L * 1000L) {

                showMessage("Nhắc nhở: " + item.title);
            }
        }
    }

    private String formatDate(long time) {
        return new SimpleDateFormat(
                "HH:mm - dd/MM/yyyy",
                new Locale("vi", "VN")
        ).format(new Date(time));
    }

    // ==================== XUẤT CSV / PDF ====================

    private void setupExport() {
        binding.btnExportReport.setOnClickListener(
                v -> showExportDialog()
        );
    }

    private void showExportDialog() {
        String[] options = "budget".equals(currentTab)
                ? new String[]{
                "Xuất ngân sách CSV",
                "Xuất ngân sách PDF"
        }
                : new String[]{
                "Xuất báo cáo CSV",
                "Xuất báo cáo PDF"
        };

        new AlertDialog.Builder(requireContext())
                .setTitle("Xuất dữ liệu")
                .setItems(options, (dialog, which) -> {
                    exportFormat = which == 0 ? "csv" : "pdf";

                    String prefix = "budget".equals(currentTab)
                            ? "NganSach_CoWallet"
                            : "BaoCao_CoWallet";

                    if (which == 0) {
                        createDocument(
                                "text/csv",
                                prefix + ".csv"
                        );
                    } else {
                        createDocument(
                                "application/pdf",
                                prefix + ".pdf"
                        );
                    }
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void createDocument(
            String mimeType,
            String fileName
    ) {
        Intent intent = new Intent(
                Intent.ACTION_CREATE_DOCUMENT
        );

        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType(mimeType);
        intent.putExtra(Intent.EXTRA_TITLE, fileName);

        createFileLauncher.launch(intent);
    }

    private void exportCsv(Uri uri) {
        try {
            OutputStream outputStream = requireContext()
                    .getContentResolver()
                    .openOutputStream(uri);

            if (outputStream == null) {
                showMessage("Không thể tạo file CSV");
                return;
            }

            BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(
                            outputStream,
                            "UTF-8"
                    )
            );

            writer.write('\uFEFF');

            if ("budget".equals(currentTab)) {
                writer.write("NGAN SACH COWALLET\n");
                writer.write("Danh muc,Da chi,Han muc,Phan tram\n");

                for (BudgetItem item : budgets) {
                    int percent = item.limit <= 0
                            ? 0
                            : (int) (item.spent * 100 / item.limit);

                    writer.write(
                            csv(item.category) + ","
                                    + item.spent + ","
                                    + item.limit + ","
                                    + percent + "%\n"
                    );
                }

            } else {
                writer.write("BAO CAO COWALLET\n");

                writer.write(
                        "Thoi gian,"
                                + csv(binding.txtPeriod.getText().toString())
                                + "\n"
                );

                writer.write(
                        "Loai bao cao,"
                                + ("group".equals(currentTab)
                                ? "Nhom" : "Ca nhan")
                                + "\n"
                );

                writer.write("Tong thu," + totalIncome + "\n");
                writer.write("Tong chi," + totalExpense + "\n");
                writer.write("Con lai," + balance + "\n\n");

                writer.write("Danh muc,So tien\n");

                if ("personal".equals(currentTab)) {
                    for (Map.Entry<String, Long> item :
                            expenseByCategory.entrySet()) {

                        String name = categoryNames.get(item.getKey());

                        if (name == null) {
                            name = "Danh mục khác";
                        }

                        writer.write(
                                csv(name) + "," + item.getValue() + "\n"
                        );
                    }

                } else {
                    writer.write(
                            "An uong,4500000\n"
                                    + "Mua sam,3000000\n"
                                    + "Di chuyen,1500000\n"
                                    + "Giai tri,1000000\n"
                    );
                }
            }

            writer.flush();
            writer.close();

            showMessage("Đã xuất CSV thành công");

        } catch (Exception e) {
            showMessage(
                    "Lỗi xuất CSV: " + e.getMessage()
            );
        }
    }

    private String csv(String value) {
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private void exportPdf(Uri uri) {
        PdfDocument document = new PdfDocument();
        OutputStream outputStream = null;

        try {
            PdfDocument.PageInfo pageInfo =
                    new PdfDocument.PageInfo.Builder(
                            595,
                            842,
                            1
                    ).create();

            PdfDocument.Page page =
                    document.startPage(pageInfo);

            Canvas canvas = page.getCanvas();

            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

            paint.setColor(DARK);
            paint.setTextSize(20f);
            paint.setFakeBoldText(true);

            String heading = "budget".equals(currentTab)
                    ? "NGAN SACH COWALLET"
                    : "BAO CAO COWALLET";

            canvas.drawText(heading, 40, 60, paint);

            paint.setTextSize(13f);
            paint.setFakeBoldText(false);

            int y = 105;

            if ("budget".equals(currentTab)) {
                canvas.drawText(
                        "Danh sach ngan sach",
                        40,
                        y,
                        paint
                );

                y += 35;

                for (BudgetItem item : budgets) {
                    int percent = item.limit <= 0
                            ? 0
                            : (int) (item.spent * 100 / item.limit);

                    canvas.drawText(
                            item.category + ": "
                                    + formatMoney(item.spent)
                                    + " / "
                                    + formatMoney(item.limit)
                                    + " (" + percent + "%)",
                            40,
                            y,
                            paint
                    );

                    y += 30;

                    if (y > 760) break;
                }

            } else {
                canvas.drawText(
                        "Thoi gian: " + binding.txtPeriod.getText(),
                        40,
                        y,
                        paint
                );

                y += 40;

                canvas.drawText(
                        "Loai bao cao: "
                                + ("group".equals(currentTab)
                                ? "Nhom" : "Ca nhan"),
                        40,
                        y,
                        paint
                );

                y += 40;

                canvas.drawText(
                        "Tong thu: " + formatMoney(totalIncome),
                        40,
                        y,
                        paint
                );

                y += 35;

                canvas.drawText(
                        "Tong chi: " + formatMoney(totalExpense),
                        40,
                        y,
                        paint
                );

                y += 35;

                canvas.drawText(
                        "Con lai: " + formatMoney(balance),
                        40,
                        y,
                        paint
                );

                y += 55;

                paint.setFakeBoldText(true);

                canvas.drawText(
                        "CHI TIET DANH MUC",
                        40,
                        y,
                        paint
                );

                paint.setFakeBoldText(false);
                y += 35;

                if ("personal".equals(currentTab)) {
                    for (Map.Entry<String, Long> item :
                            expenseByCategory.entrySet()) {

                        String name = categoryNames.get(item.getKey());

                        if (name == null) {
                            name = "Danh mục khác";
                        }

                        canvas.drawText(
                                name + ": "
                                        + formatMoney(item.getValue()),
                                40,
                                y,
                                paint
                        );

                        y += 30;

                        if (y > 760) break;
                    }

                } else {
                    String[] groupCategories = {
                            "An uong",
                            "Mua sam",
                            "Di chuyen",
                            "Giai tri"
                    };

                    long[] groupValues = {
                            4500000,
                            3000000,
                            1500000,
                            1000000
                    };

                    for (int i = 0;
                         i < groupCategories.length;
                         i++) {

                        canvas.drawText(
                                groupCategories[i] + ": "
                                        + formatMoney(groupValues[i]),
                                40,
                                y,
                                paint
                        );

                        y += 30;
                    }
                }
            }

            paint.setTextSize(10f);

            canvas.drawText(
                    "Du lieu hien tai tren ung dung CoWallet",
                    40,
                    805,
                    paint
            );

            document.finishPage(page);

            outputStream = requireContext()
                    .getContentResolver()
                    .openOutputStream(uri);

            if (outputStream == null) {
                showMessage("Không thể tạo file PDF");
                return;
            }

            document.writeTo(outputStream);
            outputStream.flush();

            showMessage("Đã xuất PDF thành công");

        } catch (Exception e) {
            showMessage(
                    "Lỗi xuất PDF: " + e.getMessage()
            );

        } finally {
            try {
                if (outputStream != null) {
                    outputStream.close();
                }
            } catch (Exception ignored) {
            }

            document.close();
        }
    }

    // ==================== TIỆN ÍCH ====================

    private int dp(int value) {
        return (int) (
                value * getResources()
                        .getDisplayMetrics()
                        .density + 0.5f
        );
    }

    private void showMessage(String message) {
        if (getContext() != null) {
            Toast.makeText(
                    requireContext(),
                    message,
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
