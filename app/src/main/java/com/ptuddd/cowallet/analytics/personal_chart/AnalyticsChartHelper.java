package com.ptuddd.cowallet.analytics.personal_chart;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;

import androidx.core.content.ContextCompat;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Description;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.ptuddd.cowallet.R;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;

public class AnalyticsChartHelper {

    public static final int[] PIE_COLORS = {
            0xFFFF628B,
            0xFF4A7EFF,
            0xFFFFB800,
            0xFF16A34A,
            0xFF8B5CF6,
            0xFF06B6D4,
            0xFFEA580C,
            0xFF64748B
    };

    private AnalyticsChartHelper() {
    }

    public static void setupPieChart(PieChart chart) {
        if (chart == null) return;
        Context context = chart.getContext();
        int surfaceColor = ContextCompat.getColor(context, R.color.cw_surface);
        int textPrimary = ContextCompat.getColor(context, R.color.cw_text_primary);
        int textSecondary = ContextCompat.getColor(context, R.color.cw_text_secondary);

        chart.setUsePercentValues(true);
        chart.setDrawHoleEnabled(true);
        chart.setHoleRadius(62f);
        chart.setTransparentCircleRadius(67f);
        chart.setHoleColor(surfaceColor);
        chart.setTransparentCircleColor(surfaceColor);
        chart.setTransparentCircleAlpha(110);

        chart.setDrawCenterText(true);
        chart.setCenterText("Tổng chi");
        chart.setCenterTextSize(12.5f);
        chart.setCenterTextColor(textPrimary);
        chart.setCenterTextTypeface(Typeface.DEFAULT_BOLD);

        chart.setDrawEntryLabels(false);
        chart.setRotationEnabled(true);
        chart.setHighlightPerTapEnabled(true);
        chart.setRotationAngle(270f);

        chart.setNoDataText("Chưa có dữ liệu chi tiêu");
        chart.setNoDataTextColor(textSecondary);

        Description description = new Description();
        description.setText("");
        chart.setDescription(description);

        Legend legend = chart.getLegend();
        legend.setEnabled(true);
        legend.setVerticalAlignment(Legend.LegendVerticalAlignment.BOTTOM);
        legend.setHorizontalAlignment(Legend.LegendHorizontalAlignment.CENTER);
        legend.setOrientation(Legend.LegendOrientation.HORIZONTAL);
        legend.setWordWrapEnabled(true);
        legend.setDrawInside(false);
        legend.setTextColor(textPrimary);
        legend.setTextSize(11f);
        legend.setForm(Legend.LegendForm.CIRCLE);
        legend.setFormSize(9f);
        legend.setXEntrySpace(12f);
        legend.setYEntrySpace(6f);

        chart.setExtraOffsets(8f, 8f, 8f, 8f);
        chart.invalidate();
    }

    public static List<PieEntry> createPieEntries(List<String> labels, List<Float> values) {
        List<PieEntry> entries = new ArrayList<>();
        if (labels == null || values == null) return entries;
        int size = Math.min(labels.size(), values.size());
        for (int i = 0; i < size; i++) {
            Float value = values.get(i);
            if (value != null && value > 0f) {
                String label = labels.get(i);
                entries.add(new PieEntry(value, label == null || label.trim().isEmpty() ? "Khác" : label));
            }
        }
        return entries;
    }

    public static void showPieChart(PieChart chart, List<PieEntry> entries, String centerText) {
        if (chart == null) return;
        setupPieChart(chart);
        if (centerText != null) {
            chart.setCenterText(centerText);
        }

        if (entries == null || entries.isEmpty()) {
            chart.clear();
            chart.setNoDataText("Chưa có dữ liệu chi tiêu");
            chart.invalidate();
            return;
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setColors(PIE_COLORS);
        dataSet.setSliceSpace(3f);
        dataSet.setSelectionShift(6f);
        dataSet.setValueTextSize(10.5f);
        dataSet.setValueTextColor(Color.WHITE);
        dataSet.setValueTypeface(Typeface.DEFAULT_BOLD);
        dataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return value >= 5f ? String.format("%.0f%%", value) : "";
            }
        });

        chart.setData(new PieData(dataSet));
        chart.animateY(600);
        chart.invalidate();
    }

    public static void setupBarChart(BarChart chart) {
        if (chart == null) return;
        Context context = chart.getContext();
        int textPrimary = ContextCompat.getColor(context, R.color.cw_text_primary);
        int textSecondary = ContextCompat.getColor(context, R.color.cw_text_secondary);
        int outlineColor = ContextCompat.getColor(context, R.color.cw_outline);

        Description description = new Description();
        description.setText("");
        chart.setDescription(description);

        chart.setNoDataText("Chưa có dữ liệu thu chi");
        chart.setNoDataTextColor(textSecondary);
        chart.setDrawGridBackground(false);
        chart.setDrawBarShadow(false);
        chart.setPinchZoom(false);
        chart.setScaleEnabled(false);
        chart.setExtraOffsets(8f, 12f, 8f, 8f);

        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setDrawAxisLine(true);
        xAxis.setAxisLineColor(outlineColor);
        xAxis.setGranularity(1f);
        xAxis.setTextColor(textPrimary);
        xAxis.setTextSize(12f);

        YAxis leftAxis = chart.getAxisLeft();
        leftAxis.setAxisMinimum(0f);
        leftAxis.setDrawAxisLine(false);
        leftAxis.setGridColor(outlineColor);
        leftAxis.setTextColor(textSecondary);
        leftAxis.setTextSize(10.5f);
        leftAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return formatCompactMoney(value);
            }
        });

        chart.getAxisRight().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.invalidate();
    }

    public static void showBarChart(BarChart chart, List<BarEntry> entries, List<String> labels) {
        if (chart == null) return;
        setupBarChart(chart);

        if (entries == null || entries.isEmpty()) {
            chart.clear();
            chart.setNoDataText("Chưa có dữ liệu thu chi");
            chart.invalidate();
            return;
        }

        Context context = chart.getContext();
        int incomeColor = ContextCompat.getColor(context, R.color.cw_income);
        int expenseColor = ContextCompat.getColor(context, R.color.cw_primary);
        int textPrimary = ContextCompat.getColor(context, R.color.cw_text_primary);

        BarDataSet dataSet = new BarDataSet(entries, "Thu - Chi");
        dataSet.setColors(incomeColor, expenseColor);
        dataSet.setValueTextColor(textPrimary);
        dataSet.setValueTextSize(11f);
        dataSet.setValueTypeface(Typeface.DEFAULT_BOLD);
        dataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return formatCompactMoney(value);
            }
        });

        BarData data = new BarData(dataSet);
        data.setBarWidth(0.45f);
        chart.setData(data);

        if (labels != null && !labels.isEmpty()) {
            chart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
            chart.getXAxis().setLabelCount(labels.size());
        }

        chart.setFitBars(true);
        chart.animateY(600);
        chart.invalidate();
    }

    private static String formatCompactMoney(float value) {
        if (value >= 1_000_000f) {
            return new DecimalFormat("#.#").format(value / 1_000_000f) + "M";
        }
        if (value >= 1_000f) {
            return new DecimalFormat("#.#").format(value / 1_000f) + "K";
        }
        return new DecimalFormat("#,###").format(value);
    }
}
