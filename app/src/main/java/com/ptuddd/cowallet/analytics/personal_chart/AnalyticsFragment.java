
package com.ptuddd.cowallet.analytics.personal_chart;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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
import androidx.fragment.app.Fragment;

import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieEntry;
import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.core.model.Budget;
import com.ptuddd.cowallet.core.model.Category;
import com.ptuddd.cowallet.core.model.GroupExpense;
import com.ptuddd.cowallet.core.model.Profile;
import com.ptuddd.cowallet.core.model.Transaction;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.databinding.FragmentAnalyticsPersonalBinding;

import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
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

    private static final String TAG = "M4_PERIOD";
    private static final String GROUP_TAG = "M4_GROUP";
    private static final String EXPORT_TAG = "M4_EXPORT";

    private FragmentAnalyticsPersonalBinding binding;
    private AnalyticsRepository repository;

    private final List<Transaction> transactions = new ArrayList<>();
    private final List<GroupExpense> groupExpenses = new ArrayList<>();
    private final List<Category> categories = new ArrayList<>();
    private final List<Budget> budgets = new ArrayList<>();
    private final List<AnalyticsReminder> reminders = new ArrayList<>();

    private final Map<String, String> memberNames = new HashMap<>();
    private final Map<String, Long> categoryTotals = new HashMap<>();

    private String selectedPeriod = "month";

    private int transactionRequestId = 0;
    private int groupRequestId = 0;

    private long totalIncome = 0;
    private long totalExpense = 0;

    private ActivityResultLauncher<String> csvLauncher;
    private ActivityResultLauncher<String> pdfLauncher;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        csvLauncher = registerForActivityResult(
                new ActivityResultContracts.CreateDocument("text/csv"),
                uri -> {
                    if (uri != null) {
                        exportCsv(uri);
                    }
                }
        );

        pdfLauncher = registerForActivityResult(
                new ActivityResultContracts.CreateDocument("application/pdf"),
                uri -> {
                    if (uri != null) {
                        exportPdf(uri);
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
                inflater,
                container,
                false
        );

        repository = new AnalyticsRepository(requireContext());

        setupTabs();
        setupPeriods();
        setupCharts();
        setupButtons();
        setupExport();

        loadCategories();
        loadTransactions();
        loadBudgets();

        return binding.getRoot();
    }

    // =========================================
    // CHUYỂN TAB
    // =========================================

    private void setupTabs() {
        binding.tabPersonal.setOnClickListener(v -> showContent("personal"));
        binding.tabGroup.setOnClickListener(v -> showContent("group"));
        binding.tabBudget.setOnClickListener(v -> showContent("budget"));
        binding.tabReminder.setOnClickListener(v -> showContent("reminder"));

        showContent("personal");
    }

    private void showContent(String tab) {
        if (binding == null) return;

        binding.layoutPersonal.setVisibility(View.GONE);
        binding.layoutGroup.setVisibility(View.GONE);
        binding.layoutBudget.setVisibility(View.GONE);
        binding.layoutReminder.setVisibility(View.GONE);

        resetTabStyle();

        switch (tab) {
            case "personal":
                binding.layoutPersonal.setVisibility(View.VISIBLE);
                selectTab(binding.tabPersonal);
                loadTransactions();
                break;

            case "group":
                binding.layoutGroup.setVisibility(View.VISIBLE);
                selectTab(binding.tabGroup);
                loadGroupExpenses();
                break;

            case "budget":
                binding.layoutBudget.setVisibility(View.VISIBLE);
                selectTab(binding.tabBudget);
                loadBudgets();
                break;

            case "reminder":
                binding.layoutReminder.setVisibility(View.VISIBLE);
                selectTab(binding.tabReminder);
                loadReminders();
                break;
        }
    }

    private void resetTabStyle() {
        binding.tabPersonal.setBackgroundResource(R.drawable.bg_analytics_tab);
        binding.tabGroup.setBackgroundResource(R.drawable.bg_analytics_tab);
        binding.tabBudget.setBackgroundResource(R.drawable.bg_analytics_tab);
        binding.tabReminder.setBackgroundResource(R.drawable.bg_analytics_tab);

        int inactiveColor = Color.parseColor("#A66B86");

        binding.tabPersonal.setTextColor(inactiveColor);
        binding.tabGroup.setTextColor(inactiveColor);
        binding.tabBudget.setTextColor(inactiveColor);
        binding.tabReminder.setTextColor(inactiveColor);
    }

    private void selectTab(TextView tab) {
        tab.setBackgroundResource(R.drawable.bg_analytics_tab_selected);
        tab.setTextColor(Color.WHITE);
    }

    private void addMessage(LinearLayout container, String message) {
        TextView textView = new TextView(requireContext());
        textView.setText(message);
        textView.setTextColor(Color.parseColor("#8491A5"));
        textView.setTextSize(13);
        textView.setPadding(0, 12, 0, 12);
        container.addView(textView);
    }

    // =========================================
    // XUẤT BÁO CÁO CSV / PDF
    // =========================================

    private void setupExport() {
        binding.btnExportReport.setOnClickListener(v -> showExportDialog());
    }

    private void showExportDialog() {
        if (!isAdded()) return;

        String[] options = {
                "Xuất báo cáo CSV",
                "Xuất báo cáo PDF"
        };

        new AlertDialog.Builder(requireContext())
                .setTitle("Xuất báo cáo")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        csvLauncher.launch("BaoCao_CoWallet.csv");
                    } else if (which == 1) {
                        pdfLauncher.launch("BaoCao_CoWallet.pdf");
                    }
                })
                .setNegativeButton("Đóng", null)
                .show();
    }

    private String getPeriodName() {
        switch (selectedPeriod) {
            case "week":
                return "7 ngày gần đây";
            case "year":
                return "Năm nay";
            default:
                return "Tháng này";
        }
    }

    private String csvEscape(String value) {
        if (value == null) return "";

        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private void exportCsv(Uri uri) {
        if (!isAdded() || uri == null) return;

        try (OutputStream outputStream =
                     requireContext().getContentResolver().openOutputStream(uri);
             OutputStreamWriter writer = new OutputStreamWriter(
                     outputStream,
                     StandardCharsets.UTF_8
             )) {

            if (outputStream == null) {
                showError("Không thể mở file để ghi dữ liệu.");
                return;
            }

            // BOM để Excel đọc tiếng Việt UTF-8.
            writer.write('\uFEFF');

            writer.write(csvEscape("BAO CAO TAI CHINH COWALLET"));
            writer.write("\n");

            writer.write(csvEscape("Kỳ thống kê"));
            writer.write(",");
            writer.write(csvEscape(getPeriodName()));
            writer.write("\n\n");

            writer.write(csvEscape("Tổng thu"));
            writer.write(",");
            writer.write(String.valueOf(totalIncome));
            writer.write("\n");

            writer.write(csvEscape("Tổng chi"));
            writer.write(",");
            writer.write(String.valueOf(totalExpense));
            writer.write("\n");

            writer.write(csvEscape("Số dư"));
            writer.write(",");
            writer.write(String.valueOf(totalIncome - totalExpense));
            writer.write("\n\n");

            writer.write(csvEscape("THỐNG KÊ CHI TIÊU THEO DANH MỤC"));
            writer.write("\n");

            writer.write(csvEscape("Danh mục"));
            writer.write(",");
            writer.write(csvEscape("Số tiền (VNĐ)"));
            writer.write("\n");

            for (Map.Entry<String, Long> entry : categoryTotals.entrySet()) {
                writer.write(csvEscape(getCategoryName(entry.getKey())));
                writer.write(",");
                writer.write(String.valueOf(entry.getValue()));
                writer.write("\n");
            }

            writer.write("\n");
            writer.write(csvEscape("Tổng số giao dịch"));
            writer.write(",");
            writer.write(String.valueOf(transactions.size()));
            writer.write("\n");

            writer.flush();

            Toast.makeText(
                    requireContext(),
                    "Xuất báo cáo CSV thành công!",
                    Toast.LENGTH_LONG
            ).show();

            Log.d(EXPORT_TAG, "Đã xuất CSV: " + uri);

        } catch (Exception e) {
            Log.e(EXPORT_TAG, "Lỗi xuất CSV", e);
            showError("Xuất CSV thất bại: " + e.getMessage());
        }
    }

    private void exportPdf(Uri uri) {
        if (!isAdded() || uri == null) return;

        PdfDocument document = new PdfDocument();

        try {
            PdfDocument.PageInfo pageInfo =
                    new PdfDocument.PageInfo.Builder(
                            595,
                            842,
                            1
                    ).create();

            PdfDocument.Page page = document.startPage(pageInfo);

            Canvas canvas = page.getCanvas();

            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

            paint.setColor(Color.BLACK);
            paint.setTextSize(22);
            paint.setTypeface(Typeface.create(
                    Typeface.DEFAULT,
                    Typeface.BOLD
            ));

            canvas.drawText("BAO CAO TAI CHINH", 40, 55, paint);

            paint.setTextSize(13);
            paint.setTypeface(Typeface.DEFAULT);

            canvas.drawText("CoWallet - Quan ly tai chinh", 40, 85, paint);
            canvas.drawText(
                    "Ky thong ke: " + getPeriodName(),
                    40,
                    115,
                    paint
            );

            String date = new SimpleDateFormat(
                    "dd/MM/yyyy HH:mm",
                    Locale.getDefault()
            ).format(new Date());

            canvas.drawText("Ngay xuat: " + date, 40, 140, paint);

            paint.setStrokeWidth(1);
            canvas.drawLine(40, 160, 555, 160, paint);

            paint.setTypeface(Typeface.create(
                    Typeface.DEFAULT,
                    Typeface.BOLD
            ));

            paint.setTextSize(16);

            canvas.drawText("TONG QUAN TAI CHINH", 40, 195, paint);

            paint.setTypeface(Typeface.DEFAULT);
            paint.setTextSize(14);

            canvas.drawText(
                    "Tong thu: " + formatMoney(totalIncome),
                    50,
                    230,
                    paint
            );

            canvas.drawText(
                    "Tong chi: " + formatMoney(totalExpense),
                    50,
                    260,
                    paint
            );

            canvas.drawText(
                    "So du: " + formatMoney(totalIncome - totalExpense),
                    50,
                    290,
                    paint
            );

            canvas.drawText(
                    "Tong so giao dich: " + transactions.size(),
                    50,
                    320,
                    paint
            );

            paint.setStrokeWidth(1);
            canvas.drawLine(40, 345, 555, 345, paint);

            paint.setTypeface(Typeface.create(
                    Typeface.DEFAULT,
                    Typeface.BOLD
            ));

            paint.setTextSize(16);

            canvas.drawText(
                    "CHI TIET CHI TIEU THEO DANH MUC",
                    40,
                    380,
                    paint
            );

            paint.setTypeface(Typeface.DEFAULT);
            paint.setTextSize(13);

            int y = 415;

            if (categoryTotals.isEmpty()) {
                canvas.drawText(
                        "Chua co du lieu chi tieu.",
                        50,
                        y,
                        paint
                );
                y += 25;

            } else {
                for (Map.Entry<String, Long> entry :
                        categoryTotals.entrySet()) {

                    String categoryName =
                            getCategoryName(entry.getKey());

                    String line = categoryName
                            + ": "
                            + formatMoney(entry.getValue());

                    canvas.drawText(line, 50, y, paint);

                    y += 25;

                    // Không vẽ tràn khỏi trang PDF.
                    if (y > 780) {
                        canvas.drawText(
                                "Xem them chi tiet trong file CSV.",
                                50,
                                800,
                                paint
                        );
                        break;
                    }
                }
            }

            document.finishPage(page);

            try (OutputStream outputStream =
                         requireContext().getContentResolver()
                                 .openOutputStream(uri)) {

                if (outputStream == null) {
                    showError("Không thể mở file PDF để ghi.");
                    return;
                }

                document.writeTo(outputStream);
                outputStream.flush();
            }

            Toast.makeText(
                    requireContext(),
                    "Xuất báo cáo PDF thành công!",
                    Toast.LENGTH_LONG
            ).show();

            Log.d(EXPORT_TAG, "Đã xuất PDF: " + uri);

        } catch (Exception e) {
            Log.e(EXPORT_TAG, "Lỗi xuất PDF", e);
            showError("Xuất PDF thất bại: " + e.getMessage());

        } finally {
            document.close();
        }
    }

    // =========================================
    // TẢI DỮ LIỆU CHI TIÊU NHÓM
    // =========================================

    private void loadGroupExpenses() {
        if (repository == null || !isAdded() || binding == null) return;

        final int requestId = ++groupRequestId;
        final String periodAtRequest = selectedPeriod;

        String[] range = AnalyticsDateHelper.getDateRange(periodAtRequest);

        Log.d(GROUP_TAG, "Bắt đầu tải chi tiêu nhóm");
        Log.d(GROUP_TAG, "Period = " + periodAtRequest);
        Log.d(GROUP_TAG, "From = " + range[0]);
        Log.d(GROUP_TAG, "To = " + range[1]);

        repository.getGroupExpensesByRange(
                range[0],
                range[1],
                new ResultCallback<List<GroupExpense>>() {
                    @Override
                    public void onSuccess(List<GroupExpense> result) {
                        if (!isAdded() || binding == null) return;
                        if (requestId != groupRequestId) return;
                        if (!periodAtRequest.equals(selectedPeriod)) return;

                        groupExpenses.clear();
                        memberNames.clear();

                        if (result != null) {
                            groupExpenses.addAll(result);
                        }

                        Log.d(
                                GROUP_TAG,
                                "Số khoản chi nhóm = " + groupExpenses.size()
                        );

                        if (groupExpenses.isEmpty()) {
                            renderGroupReport();
                            return;
                        }

                        repository.getProfilesByIds(
                                groupExpenses,
                                new ResultCallback<List<Profile>>() {
                                    @Override
                                    public void onSuccess(List<Profile> profiles) {
                                        if (!isAdded() || binding == null) return;
                                        if (requestId != groupRequestId) return;
                                        if (!periodAtRequest.equals(selectedPeriod)) return;

                                        memberNames.clear();

                                        if (profiles != null) {
                                            for (Profile profile : profiles) {
                                                if (profile == null
                                                        || profile.id == null
                                                        || profile.id.trim().isEmpty()) {
                                                    continue;
                                                }

                                                String fullName = profile.fullName;

                                                if (fullName == null
                                                        || fullName.trim().isEmpty()) {
                                                    fullName = "Thành viên";
                                                }

                                                memberNames.put(
                                                        profile.id,
                                                        fullName.trim()
                                                );
                                            }
                                        }

                                        Log.d(
                                                GROUP_TAG,
                                                "Số hồ sơ thành viên = " + memberNames.size()
                                        );

                                        renderGroupReport();
                                    }

                                    @Override
                                    public void onError(String error) {
                                        if (!isAdded() || binding == null) return;
                                        if (requestId != groupRequestId) return;

                                        Log.e(
                                                GROUP_TAG,
                                                "Không lấy được hồ sơ thành viên: " + error
                                        );

                                        renderGroupReport();
                                    }
                                }
                        );
                    }

                    @Override
                    public void onError(String error) {
                        if (!isAdded() || binding == null) return;
                        if (requestId != groupRequestId) return;

                        Log.e(GROUP_TAG, "Lỗi tải dữ liệu nhóm: " + error);

                        showError("Không tải được dữ liệu nhóm: " + error);
                    }
                }
        );
    }

    // =========================================
    // LẤY TÊN THÀNH VIÊN
    // =========================================

    private String getMemberName(String userId) {
        if (userId == null || userId.trim().isEmpty()) {
            return "Chưa xác định";
        }

        String fullName = memberNames.get(userId);

        if (fullName != null && !fullName.trim().isEmpty()) {
            return fullName.trim();
        }

        String shortId = userId.length() > 8
                ? userId.substring(0, 8)
                : userId;

        return "Thành viên (" + shortId + ")";
    }

    // =========================================
    // HIỂN THỊ BÁO CÁO NHÓM
    // =========================================

    private void renderGroupReport() {
        if (binding == null || !isAdded()) return;

        binding.groupExpenseContainer.removeAllViews();
        binding.groupMemberContainer.removeAllViews();

        long total = 0;

        Map<String, Long> expenseByTitle = new LinkedHashMap<>();
        Map<String, Long> expenseByMember = new LinkedHashMap<>();

        for (GroupExpense expense : groupExpenses) {
            if (expense == null) continue;

            total += expense.totalAmount;

            String title = expense.title;

            if (title == null || title.trim().isEmpty()) {
                title = "Khoản chi khác";
            }

            long oldTitleAmount = expenseByTitle.containsKey(title)
                    ? expenseByTitle.get(title) : 0L;

            expenseByTitle.put(
                    title,
                    oldTitleAmount + expense.totalAmount
            );

            String memberId = expense.paidBy;

            if (memberId == null || memberId.trim().isEmpty()) {
                memberId = "unknown";
            }

            long oldMemberAmount = expenseByMember.containsKey(memberId)
                    ? expenseByMember.get(memberId) : 0L;

            expenseByMember.put(
                    memberId,
                    oldMemberAmount + expense.totalAmount
            );
        }

        binding.tvGroupExpense.setText(formatMoney(total));

        if (groupExpenses.isEmpty()) {
            AnalyticsChartHelper.setupPieChart(binding.groupPieChart);
            binding.groupPieChart.clear();
            binding.groupPieChart.invalidate();

            addMessage(
                    binding.groupExpenseContainer,
                    "Chưa có khoản chi nhóm trong khoảng thời gian này."
            );

            addMessage(
                    binding.groupMemberContainer,
                    "Chưa có dữ liệu đóng góp thành viên."
            );

            return;
        }

        List<String> labels = new ArrayList<>();
        List<Float> values = new ArrayList<>();

        for (Map.Entry<String, Long> entry : expenseByTitle.entrySet()) {
            labels.add(entry.getKey());
            values.add(entry.getValue().floatValue());
        }

        List<PieEntry> pieEntries =
                AnalyticsChartHelper.createPieEntries(labels, values);

        AnalyticsChartHelper.showPieChart(
                binding.groupPieChart,
                pieEntries
        );

        for (GroupExpense expense : groupExpenses) {
            if (expense == null) continue;

            TextView item = new TextView(requireContext());

            String title = expense.title == null
                    ? "Khoản chi nhóm"
                    : expense.title;

            String memberName = getMemberName(expense.paidBy);

            String expenseDate = expense.expenseDate == null
                    ? ""
                    : expense.expenseDate;

            item.setText(
                    title
                            + "\nSố tiền: " + formatMoney(expense.totalAmount)
                            + "\nNgười thanh toán: " + memberName
                            + "\nNgày: " + expenseDate
            );

            item.setTextColor(Color.parseColor("#344054"));
            item.setTextSize(14);
            item.setPadding(16, 16, 16, 16);

            binding.groupExpenseContainer.addView(item);
        }

        for (Map.Entry<String, Long> entry : expenseByMember.entrySet()) {
            TextView item = new TextView(requireContext());

            String memberName;

            if ("unknown".equals(entry.getKey())) {
                memberName = "Chưa xác định";
            } else {
                memberName = getMemberName(entry.getKey());
            }

            item.setText(
                    "Thành viên: " + memberName
                            + "\nĐã thanh toán: "
                            + formatMoney(entry.getValue())
            );

            item.setTextColor(Color.parseColor("#344054"));
            item.setTextSize(14);
            item.setPadding(16, 16, 16, 16);

            binding.groupMemberContainer.addView(item);
        }

        Log.d(GROUP_TAG, "Tổng chi nhóm = " + total);
    }

    // =========================================
    // CHỌN THỜI GIAN
    // =========================================

    private void setupPeriods() {
        if (binding == null) return;

        binding.rgPeriod.check(binding.rbMonth.getId());

        binding.rgPeriod.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == binding.rbWeek.getId()) {
                changePeriod("week");
            } else if (checkedId == binding.rbMonth.getId()) {
                changePeriod("month");
            } else if (checkedId == binding.rbYear.getId()) {
                changePeriod("year");
            }
        });

        binding.rbWeek.setOnClickListener(v -> {
            if (binding != null) {
                binding.rgPeriod.check(binding.rbWeek.getId());
            }
        });

        binding.rbMonth.setOnClickListener(v -> {
            if (binding != null) {
                binding.rgPeriod.check(binding.rbMonth.getId());
            }
        });

        binding.rbYear.setOnClickListener(v -> {
            if (binding != null) {
                binding.rgPeriod.check(binding.rbYear.getId());
            }
        });

        updatePeriodStyle();
    }

    private void changePeriod(String period) {
        if (binding == null || !isAdded()) return;

        if (period.equals(selectedPeriod)) return;

        selectedPeriod = period;

        updatePeriodStyle();

        if (binding.layoutGroup.getVisibility() == View.VISIBLE) {
            loadGroupExpenses();
        } else {
            loadTransactions();
        }
    }

    private void updatePeriodStyle() {
        if (binding == null) return;

        int activeColor = Color.parseColor("#D45B91");
        int inactiveColor = Color.parseColor("#A66B86");

        binding.rbWeek.setTextColor(
                selectedPeriod.equals("week") ? activeColor : inactiveColor
        );

        binding.rbMonth.setTextColor(
                selectedPeriod.equals("month") ? activeColor : inactiveColor
        );

        binding.rbYear.setTextColor(
                selectedPeriod.equals("year") ? activeColor : inactiveColor
        );

        binding.rbWeek.setTypeface(
                null,
                selectedPeriod.equals("week")
                        ? Typeface.BOLD
                        : Typeface.NORMAL
        );

        binding.rbMonth.setTypeface(
                null,
                selectedPeriod.equals("month")
                        ? Typeface.BOLD
                        : Typeface.NORMAL
        );

        binding.rbYear.setTypeface(
                null,
                selectedPeriod.equals("year")
                        ? Typeface.BOLD
                        : Typeface.NORMAL
        );

        switch (selectedPeriod) {
            case "week":
                binding.tvPeriodLabel.setText("7 ngày gần đây");
                break;

            case "month":
                binding.tvPeriodLabel.setText("Tháng này");
                break;

            case "year":
                binding.tvPeriodLabel.setText("Năm nay");
                break;
        }
    }

    // =========================================
    // BIỂU ĐỒ
    // =========================================

    private void setupCharts() {
        AnalyticsChartHelper.setupPieChart(binding.pieChart);
        AnalyticsChartHelper.setupBarChart(binding.barChart);
        AnalyticsChartHelper.setupPieChart(binding.groupPieChart);
    }

    // =========================================
    // CÁC NÚT CHỨC NĂNG
    // =========================================

    private void setupButtons() {
        binding.btnAddBudget.setOnClickListener(
                v -> showBudgetDialog(null)
        );

        View btnAddReminder = binding.getRoot().findViewById(
                R.id.btnAddReminder
        );

        if (btnAddReminder != null) {
            btnAddReminder.setOnClickListener(
                    v -> showAddReminderDialog()
            );
        }
    }

    // =========================================
    // TẢI DANH MỤC
    // =========================================

    private void loadCategories() {
        repository.getCategories(new ResultCallback<List<Category>>() {
            @Override
            public void onSuccess(List<Category> result) {
                if (!isAdded() || binding == null) return;

                categories.clear();

                if (result != null) {
                    categories.addAll(result);
                }

                updateReport();
                renderBudgets();
            }

            @Override
            public void onError(String error) {
                showError("Không tải được danh mục: " + error);
            }
        });
    }

    // =========================================
    // TẢI GIAO DỊCH CÁ NHÂN
    // =========================================

    private void loadTransactions() {
        if (repository == null || !isAdded() || binding == null) return;

        final String periodAtRequest = selectedPeriod;
        final int requestId = ++transactionRequestId;

        String[] range = AnalyticsDateHelper.getDateRange(periodAtRequest);

        Log.d(TAG, "--------------------------------");
        Log.d(TAG, "Period = " + periodAtRequest);
        Log.d(TAG, "From = " + range[0]);
        Log.d(TAG, "To = " + range[1]);
        Log.d(TAG, "Request ID = " + requestId);

        repository.getTransactionsByRange(
                range[0],
                range[1],
                new ResultCallback<List<Transaction>>() {
                    @Override
                    public void onSuccess(List<Transaction> result) {
                        if (!isAdded() || binding == null) return;

                        if (requestId != transactionRequestId) {
                            Log.d(TAG, "Bỏ qua response cũ: " + requestId);
                            return;
                        }

                        if (!periodAtRequest.equals(selectedPeriod)) {
                            Log.d(TAG, "Kỳ đã thay đổi, bỏ qua response.");
                            return;
                        }

                        transactions.clear();

                        if (result != null) {
                            transactions.addAll(result);
                        }

                        Log.d(
                                TAG,
                                "Period = " + periodAtRequest
                                        + " | Transactions = "
                                        + transactions.size()
                        );

                        updateReport();
                    }

                    @Override
                    public void onError(String error) {
                        if (!isAdded() || binding == null) return;

                        if (requestId != transactionRequestId) return;

                        showError("Không tải được giao dịch: " + error);
                    }
                }
        );
    }

    // =========================================
    // TÍNH TOÁN THU CHI CÁ NHÂN
    // =========================================

    private void updateReport() {
        if (binding == null) return;

        totalIncome = 0;
        totalExpense = 0;
        categoryTotals.clear();

        for (Transaction transaction : transactions) {
            if (transaction == null) continue;

            String type = transaction.type == null
                    ? ""
                    : transaction.type.toLowerCase(Locale.ROOT);

            if (type.equals("income") || type.equals("thu")) {
                totalIncome += transaction.amount;

            } else if (type.equals("expense") || type.equals("chi")) {
                totalExpense += transaction.amount;

                if (transaction.categoryId != null) {
                    long oldAmount = categoryTotals.containsKey(
                            transaction.categoryId
                    ) ? categoryTotals.get(transaction.categoryId) : 0L;

                    categoryTotals.put(
                            transaction.categoryId,
                            oldAmount + transaction.amount
                    );
                }
            }
        }

        binding.tvIncome.setText(formatMoney(totalIncome));
        binding.tvExpense.setText(formatMoney(totalExpense));
        binding.tvBalance.setText(formatMoney(totalIncome - totalExpense));

        renderCharts();
        renderBudgets();
    }

    // =========================================
    // HIỂN THỊ BIỂU ĐỒ CÁ NHÂN
    // =========================================

    private void renderCharts() {
        if (binding == null) return;

        List<String> categoryNames = new ArrayList<>();
        List<Float> categoryAmounts = new ArrayList<>();

        for (Map.Entry<String, Long> entry : categoryTotals.entrySet()) {
            categoryNames.add(getCategoryName(entry.getKey()));
            categoryAmounts.add(entry.getValue().floatValue());
        }

        List<PieEntry> pieEntries =
                AnalyticsChartHelper.createPieEntries(
                        categoryNames,
                        categoryAmounts
                );

        AnalyticsChartHelper.showPieChart(
                binding.pieChart,
                pieEntries
        );

        List<Float> barValues = new ArrayList<>();
        barValues.add((float) totalIncome);
        barValues.add((float) totalExpense);

        List<BarEntry> barEntries =
                AnalyticsChartHelper.createBarEntries(barValues);

        List<String> barLabels = new ArrayList<>();
        barLabels.add("Thu");
        barLabels.add("Chi");

        AnalyticsChartHelper.showBarChart(
                binding.barChart,
                barEntries,
                barLabels,
                "Thu chi"
        );
    }

    // =========================================
    // TÌM TÊN DANH MỤC
    // =========================================

    private String getCategoryName(String categoryId) {
        for (Category category : categories) {
            if (category != null
                    && category.id != null
                    && category.id.equals(categoryId)) {

                return category.name == null
                        ? "Khác"
                        : category.name;
            }
        }

        return "Khác";
    }

    // =========================================
    // NGÂN SÁCH - TẢI DỮ LIỆU
    // =========================================

    private void loadBudgets() {
        if (repository == null || !isAdded()) return;

        repository.getBudgets(new ResultCallback<List<Budget>>() {
            @Override
            public void onSuccess(List<Budget> result) {
                if (!isAdded() || binding == null) return;

                budgets.clear();

                if (result != null) {
                    budgets.addAll(result);
                }

                renderBudgets();
            }

            @Override
            public void onError(String error) {
                showError("Không tải được ngân sách: " + error);
            }
        });
    }

    // =========================================
    // NGÂN SÁCH - HIỂN THỊ
    // =========================================

    private void renderBudgets() {
        if (binding == null || !isAdded()) return;

        AnalyticsBudgetHelper.renderBudgets(
                requireContext(),
                binding.budgetContainer,
                budgets,
                categories,
                categoryTotals,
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

    // =========================================
    // NGÂN SÁCH - THÊM / SỬA
    // =========================================

    private void showBudgetDialog(Budget editingBudget) {
        if (!isAdded()) return;

        if (categories.isEmpty()) {
            showError("Chưa có danh mục. Vui lòng tải lại danh mục.");
            loadCategories();
            return;
        }

        Context context = requireContext();

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);

        int padding = (int) (
                20 * getResources().getDisplayMetrics().density
        );

        layout.setPadding(padding, padding, padding, padding);

        TextView categoryLabel = new TextView(context);
        categoryLabel.setText("Chọn danh mục");
        layout.addView(categoryLabel);

        Spinner categorySpinner = new Spinner(context);

        List<String> categoryNames = new ArrayList<>();
        int selectedPosition = 0;

        for (int i = 0; i < categories.size(); i++) {
            Category category = categories.get(i);

            categoryNames.add(
                    category.name == null
                            ? "Danh mục khác"
                            : category.name
            );

            if (editingBudget != null
                    && editingBudget.categoryId != null
                    && editingBudget.categoryId.equals(category.id)) {
                selectedPosition = i;
            }
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                context,
                android.R.layout.simple_spinner_item,
                categoryNames
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        categorySpinner.setAdapter(adapter);
        categorySpinner.setSelection(selectedPosition);
        layout.addView(categorySpinner);

        EditText amountInput = new EditText(context);
        amountInput.setHint("Hạn mức ngân sách (VNĐ)");
        amountInput.setInputType(InputType.TYPE_CLASS_NUMBER);

        if (editingBudget != null) {
            amountInput.setText(
                    String.valueOf(editingBudget.limitAmount)
            );
        }

        layout.addView(amountInput);

        String dialogTitle = editingBudget == null
                ? "Thêm ngân sách"
                : "Chỉnh sửa ngân sách";

        new AlertDialog.Builder(context)
                .setTitle(dialogTitle)
                .setView(layout)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Lưu", (dialog, which) -> {

                    int position =
                            categorySpinner.getSelectedItemPosition();

                    if (position < 0 || position >= categories.size()) {
                        showError("Vui lòng chọn danh mục.");
                        return;
                    }

                    String amountText = amountInput.getText()
                            .toString()
                            .trim();

                    if (amountText.isEmpty()) {
                        showError("Vui lòng nhập hạn mức.");
                        return;
                    }

                    long amount;

                    try {
                        amount = Long.parseLong(amountText);
                    } catch (NumberFormatException e) {
                        showError("Hạn mức không hợp lệ.");
                        return;
                    }

                    if (amount <= 0) {
                        showError("Hạn mức phải lớn hơn 0.");
                        return;
                    }

                    Category selectedCategory = categories.get(position);

                    if (selectedCategory.id == null
                            || selectedCategory.id.trim().isEmpty()) {
                        showError("Danh mục không có ID hợp lệ.");
                        return;
                    }

                    Map<String, Object> body = new HashMap<>();

                    body.put("category_id", selectedCategory.id);
                    body.put(
                            "month_key",
                            new SimpleDateFormat(
                                    "yyyy-MM",
                                    Locale.US
                            ).format(new Date())
                    );
                    body.put("limit_amount", amount);

                    if (editingBudget == null) {
                        createBudget(body);
                    } else {
                        updateBudget(editingBudget.id, body);
                    }
                })
                .show();
    }

    private void createBudget(Map<String, Object> body) {
        repository.createBudget(
                body,
                new ResultCallback<List<Budget>>() {
                    @Override
                    public void onSuccess(List<Budget> result) {
                        if (!isAdded() || binding == null) return;

                        Toast.makeText(
                                requireContext(),
                                "Đã thêm ngân sách.",
                                Toast.LENGTH_SHORT
                        ).show();

                        loadBudgets();
                    }

                    @Override
                    public void onError(String error) {
                        showError("Không thêm được ngân sách: " + error);
                    }
                }
        );
    }

    private void updateBudget(
            String budgetId,
            Map<String, Object> body
    ) {
        if (budgetId == null || budgetId.trim().isEmpty()) {
            showError("Không tìm thấy ID ngân sách.");
            return;
        }

        repository.updateBudget(
                budgetId,
                body,
                new ResultCallback<List<Budget>>() {
                    @Override
                    public void onSuccess(List<Budget> result) {
                        if (!isAdded() || binding == null) return;

                        Toast.makeText(
                                requireContext(),
                                "Đã cập nhật ngân sách.",
                                Toast.LENGTH_SHORT
                        ).show();

                        loadBudgets();
                    }

                    @Override
                    public void onError(String error) {
                        showError("Không sửa được ngân sách: " + error);
                    }
                }
        );
    }

    private void confirmDeleteBudget(Budget budget) {
        if (!isAdded() || budget == null) return;

        new AlertDialog.Builder(requireContext())
                .setTitle("Xóa ngân sách")
                .setMessage(
                        "Bạn có chắc chắn muốn xóa ngân sách này?"
                )
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xóa", (dialog, which) -> {

                    if (budget.id == null || budget.id.trim().isEmpty()) {
                        showError("Không tìm thấy ID ngân sách.");
                        return;
                    }

                    repository.deleteBudget(
                            budget.id,
                            new ResultCallback<Void>() {
                                @Override
                                public void onSuccess(Void result) {
                                    if (!isAdded() || binding == null) return;

                                    Toast.makeText(
                                            requireContext(),
                                            "Đã xóa ngân sách.",
                                            Toast.LENGTH_SHORT
                                    ).show();

                                    loadBudgets();
                                }

                                @Override
                                public void onError(String error) {
                                    showError(
                                            "Không xóa được ngân sách: " + error
                                    );
                                }
                            }
                    );
                })
                .show();
    }

    // =========================================
    // THÊM NHẮC NHỞ
    // =========================================

    private void showAddReminderDialog() {
        if (!isAdded()) return;

        Context context = requireContext();

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);

        int padding = (int) (
                20 * getResources().getDisplayMetrics().density
        );

        layout.setPadding(padding, padding, padding, padding);

        EditText titleInput = new EditText(context);
        titleInput.setHint("Tên nhắc nhở");

        EditText timeInput = new EditText(context);
        timeInput.setHint("Thời gian (ví dụ: 08:00)");

        EditText descriptionInput = new EditText(context);
        descriptionInput.setHint("Mô tả");

        layout.addView(titleInput);
        layout.addView(timeInput);
        layout.addView(descriptionInput);

        new AlertDialog.Builder(context)
                .setTitle("Thêm nhắc nhở")
                .setView(layout)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Lưu", (dialog, which) -> {

                    String title = titleInput.getText()
                            .toString()
                            .trim();

                    String time = timeInput.getText()
                            .toString()
                            .trim();

                    String description = descriptionInput.getText()
                            .toString()
                            .trim();

                    if (title.isEmpty() || time.isEmpty()) {
                        Toast.makeText(
                                context,
                                "Vui lòng nhập tên và thời gian.",
                                Toast.LENGTH_SHORT
                        ).show();
                        return;
                    }

                    String remindAt = convertTimeToIso(time);

                    if (remindAt == null) {
                        Toast.makeText(
                                context,
                                "Thời gian không hợp lệ. Hãy nhập dạng HH:mm, ví dụ 08:00.",
                                Toast.LENGTH_LONG
                        ).show();
                        return;
                    }

                    repository.createReminder(
                            title,
                            description,
                            remindAt,
                            new ResultCallback<List<AnalyticsReminder>>() {
                                @Override
                                public void onSuccess(
                                        List<AnalyticsReminder> result
                                ) {
                                    if (!isAdded() || binding == null) return;

                                    Toast.makeText(
                                            requireContext(),
                                            "Đã lưu nhắc nhở lên Supabase.",
                                            Toast.LENGTH_SHORT
                                    ).show();

                                    loadReminders();
                                }

                                @Override
                                public void onError(String error) {
                                    showError(
                                            "Không thêm được nhắc nhở: " + error
                                    );
                                }
                            }
                    );
                })
                .show();
    }

    // =========================================
    // CHUYỂN GIỜ THÀNH ISO 8601
    // =========================================

    private String convertTimeToIso(String time) {
        try {
            SimpleDateFormat inputFormat =
                    new SimpleDateFormat("HH:mm", Locale.US);

            inputFormat.setLenient(false);

            Date parsedTime = inputFormat.parse(time);

            if (parsedTime == null) return null;

            Calendar selectedCalendar = Calendar.getInstance();
            Calendar timeCalendar = Calendar.getInstance();

            timeCalendar.setTime(parsedTime);

            selectedCalendar.set(
                    Calendar.HOUR_OF_DAY,
                    timeCalendar.get(Calendar.HOUR_OF_DAY)
            );

            selectedCalendar.set(
                    Calendar.MINUTE,
                    timeCalendar.get(Calendar.MINUTE)
            );

            selectedCalendar.set(Calendar.SECOND, 0);
            selectedCalendar.set(Calendar.MILLISECOND, 0);

            SimpleDateFormat outputFormat =
                    new SimpleDateFormat(
                            "yyyy-MM-dd'T'HH:mm:ssXXX",
                            Locale.US
                    );

            outputFormat.setTimeZone(TimeZone.getDefault());

            return outputFormat.format(selectedCalendar.getTime());

        } catch (Exception e) {
            return null;
        }
    }

    // =========================================
    // TẢI NHẮC NHỞ
    // =========================================

    private void loadReminders() {
        if (repository == null || !isAdded() || binding == null) return;

        repository.getReminders(
                new ResultCallback<List<AnalyticsReminder>>() {
                    @Override
                    public void onSuccess(List<AnalyticsReminder> result) {
                        if (!isAdded() || binding == null) return;

                        reminders.clear();

                        if (result != null) {
                            reminders.addAll(result);
                        }

                        renderReminders();
                    }

                    @Override
                    public void onError(String error) {
                        showError("Không tải được nhắc nhở: " + error);
                    }
                }
        );
    }

    // =========================================
    // HIỂN THỊ VÀ XÓA NHẮC NHỞ
    // =========================================

    private void renderReminders() {
        if (binding == null || !isAdded()) return;

        AnalyticsReminderHelper.renderReminders(
                requireContext(),
                binding.reminderContainer,
                reminders,
                reminder -> {

                    repository.deleteReminder(
                            reminder.id,
                            new ResultCallback<Void>() {
                                @Override
                                public void onSuccess(Void result) {
                                    if (!isAdded() || binding == null) return;

                                    Toast.makeText(
                                            requireContext(),
                                            "Đã xóa nhắc nhở.",
                                            Toast.LENGTH_SHORT
                                    ).show();

                                    loadReminders();
                                }

                                @Override
                                public void onError(String error) {
                                    showError(
                                            "Không xóa được nhắc nhở: " + error
                                    );
                                }
                            }
                    );
                }
        );
    }

    // =========================================
    // ĐỊNH DẠNG TIỀN
    // =========================================

    private String formatMoney(long amount) {
        return String.format(
                Locale.getDefault(),
                "%,d đ",
                amount
        );
    }

    // =========================================
    // THÔNG BÁO LỖI
    // =========================================

    private void showError(String message) {
        if (!isAdded()) return;

        Toast.makeText(
                requireContext(),
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    // =========================================
    // HỦY VIEW
    // =========================================

    @Override
    public void onDestroyView() {
        transactionRequestId++;
        groupRequestId++;

        super.onDestroyView();
        binding = null;
    }
}
