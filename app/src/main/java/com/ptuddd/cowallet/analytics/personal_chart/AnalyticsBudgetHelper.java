
package com.ptuddd.cowallet.analytics.personal_chart;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.ptuddd.cowallet.core.model.Budget;
import com.ptuddd.cowallet.core.model.Category;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.text.DecimalFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AnalyticsBudgetHelper {

    private static final int PINK = Color.rgb(217, 87, 145);
    private static final int TEXT = Color.rgb(113, 54, 79);
    private static final int MUTED = Color.rgb(167, 124, 145);
    private static final int GOLD = Color.rgb(224, 177, 105);
    private static final int GREEN = Color.rgb(49, 157, 123);
    private static final int RED = Color.rgb(213, 70, 95);

    private AnalyticsBudgetHelper() {
    }

    public interface BudgetActionListener {
        void onEdit(Budget budget);

        void onDelete(Budget budget);
    }

    // =========================================
    // HIỂN THỊ DANH SÁCH NGÂN SÁCH
    // =========================================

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

            String categoryId = getStringValue(
                    budget,
                    "categoryId",
                    "category_id"
            );

            String categoryName = findCategoryName(
                    categories,
                    categoryId
            );

            // Đã sửa: đọc đúng trường limitAmount của Budget.java
            float limit = getNumberValue(
                    budget,
                    "limitAmount",
                    "limit_amount",
                    "amount",
                    "limit",
                    "budgetAmount",
                    "budget_amount"
            );

            float spent = 0f;

            if (categoryTotals != null && categoryId != null) {
                Long value = categoryTotals.get(categoryId);

                if (value != null) {
                    spent = value.floatValue();
                }
            }

            addBudgetCard(
                    context,
                    container,
                    budget,
                    categoryName,
                    spent,
                    limit,
                    listener
            );
        }

        if (container.getChildCount() == 0) {
            addEmptyState(context, container);
        }
    }

    // =========================================
    // TẠO THẺ NGÂN SÁCH
    // =========================================

    private static void addBudgetCard(
            Context context,
            LinearLayout container,
            Budget budget,
            String categoryName,
            float spent,
            float limit,
            BudgetActionListener listener
    ) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);

        card.setPadding(
                dp(context, 17),
                dp(context, 16),
                dp(context, 17),
                dp(context, 16)
        );

        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.WHITE);
        background.setCornerRadius(dp(context, 20));
        background.setStroke(
                dp(context, 1),
                Color.rgb(246, 215, 229)
        );

        card.setBackground(background);
        card.setElevation(dp(context, 2));

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        cardParams.bottomMargin = dp(context, 13);

        container.addView(card, cardParams);

        // Header
        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView category = new TextView(context);
        category.setText("✧  " + categoryName);
        category.setTextColor(TEXT);
        category.setTextSize(15);
        category.setTypeface(null, Typeface.BOLD);
        category.setMaxLines(2);

        header.addView(
                category,
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                )
        );

        TextView status = new TextView(context);
        status.setTextSize(10);
        status.setTypeface(null, Typeface.BOLD);

        status.setPadding(
                dp(context, 10),
                dp(context, 6),
                dp(context, 10),
                dp(context, 6)
        );

        header.addView(status);
        card.addView(header);

        // Số tiền đã chi / hạn mức
        TextView amount = new TextView(context);

        amount.setText(
                formatMoney(spent)
                        + " / "
                        + formatMoney(limit)
        );

        amount.setTextColor(PINK);
        amount.setTextSize(17);
        amount.setTypeface(null, Typeface.BOLD);

        LinearLayout.LayoutParams amountParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        amountParams.topMargin = dp(context, 14);
        card.addView(amount, amountParams);

        // Tính phần trăm
        float percent = limit > 0
                ? (spent / limit) * 100f
                : 0f;

        int progress = Math.min(
                100,
                Math.max(0, (int) percent)
        );

        // Thanh tiến độ nền
        LinearLayout progressBackground = new LinearLayout(context);
        progressBackground.setOrientation(LinearLayout.HORIZONTAL);

        progressBackground.setBackground(
                createRoundedDrawable(
                        Color.rgb(250, 229, 238),
                        dp(context, 20)
                )
        );

        LinearLayout.LayoutParams progressParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(context, 10)
                );

        progressParams.topMargin = dp(context, 12);

        card.addView(progressBackground, progressParams);

        // Thanh tiến độ thực tế
        if (progress > 0) {
            View progressView = new View(context);

            int progressColor = percent >= 100
                    ? RED
                    : percent >= 80
                      ? GOLD
                      : PINK;

            progressView.setBackground(
                    createRoundedDrawable(
                            progressColor,
                            dp(context, 20)
                    )
            );

            progressBackground.addView(
                    progressView,
                    new LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            progress
                    )
            );
        }

        // Phần trăm sử dụng
        TextView percentText = new TextView(context);

        percentText.setText(
                String.format(
                        Locale.getDefault(),
                        "%.1f%% ngân sách đã sử dụng",
                        percent
                )
        );

        percentText.setTextColor(MUTED);
        percentText.setTextSize(11);

        LinearLayout.LayoutParams percentParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        percentParams.topMargin = dp(context, 9);

        card.addView(percentText, percentParams);

        // Trạng thái ngân sách
        if (limit <= 0) {
            setStatus(
                    status,
                    "Chưa đặt hạn mức",
                    Color.rgb(255, 235, 244),
                    MUTED
            );

        } else if (percent >= 100) {
            setStatus(
                    status,
                    "Vượt ngân sách",
                    Color.rgb(255, 231, 234),
                    RED
            );

        } else if (percent >= 80) {
            setStatus(
                    status,
                    "Sắp chạm mức",
                    Color.rgb(255, 244, 222),
                    GOLD
            );

        } else {
            setStatus(
                    status,
                    "Đang an toàn",
                    Color.rgb(229, 247, 240),
                    GREEN
            );
        }

        // Số tiền còn lại
        TextView remaining = new TextView(context);

        if (limit > spent) {
            remaining.setText(
                    "Còn lại: " + formatMoney(limit - spent)
            );

        } else if (limit > 0) {
            remaining.setText(
                    "Đã vượt: " + formatMoney(spent - limit)
            );

        } else {
            remaining.setText("Chưa có hạn mức ngân sách");
        }

        remaining.setTextColor(TEXT);
        remaining.setTextSize(12);
        remaining.setTypeface(null, Typeface.BOLD);

        LinearLayout.LayoutParams remainingParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        remainingParams.topMargin = dp(context, 11);

        card.addView(remaining, remainingParams);

        // Các nút thao tác
        LinearLayout actions = new LinearLayout(context);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.END);

        LinearLayout.LayoutParams actionsParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        actionsParams.topMargin = dp(context, 12);

        card.addView(actions, actionsParams);

        TextView edit = createActionText(
                context,
                "Chỉnh sửa",
                PINK
        );

        TextView delete = createActionText(
                context,
                "Xóa",
                RED
        );

        actions.addView(edit);
        actions.addView(delete);

        edit.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEdit(budget);
            }
        });

        delete.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDelete(budget);
            }
        });
    }

    // =========================================
    // TRẠNG THÁI TRỐNG
    // =========================================

    private static void addEmptyState(
            Context context,
            LinearLayout container
    ) {
        LinearLayout empty = new LinearLayout(context);
        empty.setOrientation(LinearLayout.VERTICAL);
        empty.setGravity(Gravity.CENTER);

        empty.setPadding(
                dp(context, 20),
                dp(context, 30),
                dp(context, 20),
                dp(context, 30)
        );

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.WHITE);
        bg.setCornerRadius(dp(context, 20));
        bg.setStroke(
                dp(context, 1),
                Color.rgb(246, 215, 229)
        );

        empty.setBackground(bg);

        TextView icon = new TextView(context);
        icon.setText("✧");
        icon.setTextColor(PINK);
        icon.setTextSize(36);
        icon.setGravity(Gravity.CENTER);

        empty.addView(icon);

        TextView message = new TextView(context);
        message.setText("Chưa có ngân sách nào");
        message.setTextColor(TEXT);
        message.setTextSize(15);
        message.setTypeface(null, Typeface.BOLD);
        message.setGravity(Gravity.CENTER);

        LinearLayout.LayoutParams messageParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        messageParams.topMargin = dp(context, 8);

        empty.addView(message, messageParams);

        TextView hint = new TextView(context);

        hint.setText(
                "Thêm ngân sách để quản lý chi tiêu hiệu quả hơn nhé!"
        );

        hint.setTextColor(MUTED);
        hint.setTextSize(11);
        hint.setGravity(Gravity.CENTER);

        LinearLayout.LayoutParams hintParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        hintParams.topMargin = dp(context, 6);

        empty.addView(hint, hintParams);

        container.addView(empty);
    }

    // =========================================
    // HIỂN THỊ NHÃN TRẠNG THÁI
    // =========================================

    private static void setStatus(
            TextView view,
            String text,
            int backgroundColor,
            int textColor
    ) {
        view.setText(text);
        view.setTextColor(textColor);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(backgroundColor);
        bg.setCornerRadius(100);

        view.setBackground(bg);
    }

    // =========================================
    // TẠO NÚT CHỈNH SỬA / XÓA
    // =========================================

    private static TextView createActionText(
            Context context,
            String text,
            int color
    ) {
        TextView view = new TextView(context);

        view.setText(text);
        view.setTextColor(color);
        view.setTextSize(12);
        view.setTypeface(null, Typeface.BOLD);

        view.setPadding(
                dp(context, 12),
                dp(context, 8),
                dp(context, 12),
                dp(context, 8)
        );

        return view;
    }

    // =========================================
    // TẠO BACKGROUND BO GÓC
    // =========================================

    private static GradientDrawable createRoundedDrawable(
            int color,
            float radius
    ) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);

        return drawable;
    }

    // =========================================
    // TÌM TÊN DANH MỤC
    // =========================================

    private static String findCategoryName(
            List<Category> categories,
            String categoryId
    ) {
        if (categories != null && categoryId != null) {
            for (Category category : categories) {
                if (category == null) continue;

                String id = getStringValue(category, "id");

                if (categoryId.equals(id)) {
                    String name = getStringValue(
                            category,
                            "name"
                    );

                    if (name != null && !name.isEmpty()) {
                        return name;
                    }
                }
            }
        }

        return "Danh mục khác";
    }

    // =========================================
    // ĐỌC GIÁ TRỊ STRING
    // =========================================

    private static String getStringValue(
            Object object,
            String... names
    ) {
        if (object == null) return null;

        for (String name : names) {

            // Thử getter trùng tên
            try {
                Method method = object.getClass().getMethod(name);
                Object value = method.invoke(object);

                if (value != null) {
                    return String.valueOf(value);
                }
            } catch (Exception ignored) {
            }

            // Thử getter get...
            try {
                String getter = "get"
                        + Character.toUpperCase(name.charAt(0))
                        + name.substring(1);

                Method method = object.getClass().getMethod(getter);
                Object value = method.invoke(object);

                if (value != null) {
                    return String.valueOf(value);
                }
            } catch (Exception ignored) {
            }

            // Thử đọc field trực tiếp
            try {
                Field field = object.getClass().getDeclaredField(name);
                field.setAccessible(true);

                Object value = field.get(object);

                if (value != null) {
                    return String.valueOf(value);
                }
            } catch (Exception ignored) {
            }
        }

        return null;
    }

    // =========================================
    // ĐỌC GIÁ TRỊ SỐ
    // =========================================

    private static float getNumberValue(
            Object object,
            String... names
    ) {
        String value = getStringValue(object, names);

        if (value == null) return 0f;

        try {
            return Float.parseFloat(value);
        } catch (NumberFormatException ignored) {
            return 0f;
        }
    }

    // =========================================
    // ĐỊNH DẠNG TIỀN
    // =========================================

    private static String formatMoney(float amount) {
        return new DecimalFormat("#,##0").format(amount) + " đ";
    }

    // =========================================
    // ĐỔI DP
    // =========================================

    private static int dp(Context context, float value) {
        return (int) (
                value * context.getResources()
                        .getDisplayMetrics().density + 0.5f
        );
    }
}
