package com.ptuddd.cowallet.analytics.personal_chart;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.core.model.Budget;
import com.ptuddd.cowallet.core.model.Category;

import java.text.DecimalFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class AnalyticsBudgetHelper {

    private AnalyticsBudgetHelper() {
    }

    public interface BudgetActionListener {
        void onEdit(Budget budget);
        void onDelete(Budget budget);
    }

    public static void renderProgressTrack(Context context, LinearLayout track, float percent, int fillColor) {
        if (context == null || track == null) return;
        track.removeAllViews();
        track.setWeightSum(100f);
        track.setBackground(createRoundedDrawable(
                ContextCompat.getColor(context, R.color.cw_surface_variant),
                dp(context, 8)
        ));

        float clamped = Math.max(0f, Math.min(100f, percent));
        if (clamped > 0f) {
            View fill = new View(context);
            fill.setBackground(createRoundedDrawable(fillColor, dp(context, 8)));
            track.addView(fill, new LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    clamped
            ));
        }
    }

    public static void renderBudgets(
            Context context,
            LinearLayout container,
            List<Budget> budgets,
            List<Category> categories,
            Map<String, Long> categoryTotals,
            BudgetActionListener listener
    ) {
        if (context == null || container == null) return;
        container.removeAllViews();

        if (budgets == null || budgets.isEmpty()) {
            addEmptyState(context, container);
            return;
        }

        for (Budget budget : budgets) {
            if (budget == null) continue;
            String categoryName = findCategoryName(categories, budget.categoryId);
            long limit = budget.limitAmount;
            long spent = (categoryTotals != null && budget.categoryId != null && categoryTotals.containsKey(budget.categoryId))
                    ? categoryTotals.get(budget.categoryId)
                    : 0L;
            addBudgetCard(context, container, budget, categoryName, spent, limit, listener);
        }
    }

    private static void addBudgetCard(
            Context context,
            LinearLayout container,
            Budget budget,
            String categoryName,
            long spent,
            long limit,
            BudgetActionListener listener
    ) {
        int surface = ContextCompat.getColor(context, R.color.cw_surface);
        int outline = ContextCompat.getColor(context, R.color.cw_outline);
        int textPrimary = ContextCompat.getColor(context, R.color.cw_text_primary);
        int textSecondary = ContextCompat.getColor(context, R.color.cw_text_secondary);
        int red = ContextCompat.getColor(context, R.color.cw_expense);
        int redBg = ContextCompat.getColor(context, R.color.cw_expense_container);
        int gold = ContextCompat.getColor(context, R.color.cw_gold);
        int goldBg = ContextCompat.getColor(context, R.color.cw_gold_container);
        int green = ContextCompat.getColor(context, R.color.cw_income);
        int greenBg = ContextCompat.getColor(context, R.color.cw_income_container);
        int secondary = ContextCompat.getColor(context, R.color.cw_secondary);

        float percent = limit > 0 ? (spent * 100f) / limit : 0f;
        int accentColor = percent >= 100f ? red : (percent >= 80f ? gold : green);
        int badgeBg = percent >= 100f ? redBg : (percent >= 80f ? goldBg : greenBg);
        String statusText = percent >= 100f ? "Vượt mức" : (percent >= 80f ? "Sắp vượt" : "An toàn");

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(context, 16), dp(context, 14), dp(context, 16), dp(context, 12));

        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(surface);
        cardBg.setCornerRadius(dp(context, 16));
        cardBg.setStroke(dp(context, 1), outline);
        card.setBackground(cardBg);

        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cardParams.bottomMargin = dp(context, 12);
        container.addView(card, cardParams);

        // Header: Category name + percentage badge
        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvCategory = new TextView(context);
        tvCategory.setText(categoryName);
        tvCategory.setTextColor(textPrimary);
        tvCategory.setTextSize(15);
        tvCategory.setTypeface(null, Typeface.BOLD);
        header.addView(tvCategory, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvBadge = new TextView(context);
        tvBadge.setText(String.format(Locale.getDefault(), "%.0f%% • %s", percent, statusText));
        tvBadge.setTextSize(11);
        tvBadge.setTypeface(null, Typeface.BOLD);
        tvBadge.setTextColor(accentColor);
        tvBadge.setBackground(createRoundedDrawable(badgeBg, dp(context, 10)));
        tvBadge.setPadding(dp(context, 9), dp(context, 4), dp(context, 9), dp(context, 4));
        header.addView(tvBadge);
        card.addView(header);

        // Amount spent / limit
        TextView tvAmount = new TextView(context);
        tvAmount.setText(formatMoney(spent) + " / " + formatMoney(limit));
        tvAmount.setTextColor(accentColor);
        tvAmount.setTextSize(15.5f);
        tvAmount.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams amtParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        amtParams.topMargin = dp(context, 8);
        card.addView(tvAmount, amtParams);

        // Proportional progress bar (weightSum = 100)
        LinearLayout progressTrack = new LinearLayout(context);
        progressTrack.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams trackParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(context, 8)
        );
        trackParams.topMargin = dp(context, 10);
        card.addView(progressTrack, trackParams);
        renderProgressTrack(context, progressTrack, percent, accentColor);

        // Footer: remaining + edit/delete actions
        LinearLayout footer = new LinearLayout(context);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams footerParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        footerParams.topMargin = dp(context, 10);
        card.addView(footer, footerParams);

        TextView tvRemain = new TextView(context);
        tvRemain.setText(limit >= spent
                ? "Còn lại: " + formatMoney(limit - spent)
                : "Đã vượt: " + formatMoney(spent - limit));
        tvRemain.setTextColor(textSecondary);
        tvRemain.setTextSize(12);
        footer.addView(tvRemain, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvEdit = createActionText(context, "Sửa", secondary);
        tvEdit.setOnClickListener(v -> {
            if (listener != null) listener.onEdit(budget);
        });
        footer.addView(tvEdit);

        TextView tvDelete = createActionText(context, "Xóa", red);
        tvDelete.setOnClickListener(v -> {
            if (listener != null) listener.onDelete(budget);
        });
        footer.addView(tvDelete);
    }

    private static TextView createActionText(Context context, String text, int color) {
        TextView tv = new TextView(context);
        tv.setText(text);
        tv.setTextColor(color);
        tv.setTextSize(12.5f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setPadding(dp(context, 12), dp(context, 4), dp(context, 4), dp(context, 4));
        return tv;
    }

    private static void addEmptyState(Context context, LinearLayout container) {
        TextView empty = new TextView(context);
        empty.setText("Chưa có ngân sách nào trong tháng này.\nNhấn \"+ Đặt hạn mức\" để thiết lập.");
        empty.setTextColor(ContextCompat.getColor(context, R.color.cw_text_secondary));
        empty.setTextSize(13.5f);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(dp(context, 16), dp(context, 28), dp(context, 16), dp(context, 28));
        container.addView(empty);
    }

    public static String findCategoryName(List<Category> categories, String categoryId) {
        if (categories == null || categoryId == null) return "Danh mục khác";
        for (Category c : categories) {
            if (c != null && categoryId.equals(c.id)) {
                return c.name != null && !c.name.trim().isEmpty() ? c.name : "Danh mục khác";
            }
        }
        return "Danh mục khác";
    }

    private static GradientDrawable createRoundedDrawable(int color, int radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radiusPx);
        return d;
    }

    public static String formatMoney(long amount) {
        DecimalFormat formatter = new DecimalFormat("#,###");
        return formatter.format(Math.abs(amount)).replace(",", ".") + " đ";
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
