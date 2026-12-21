
package com.ptuddd.cowallet.analytics.personal_chart;

import android.graphics.Color;
import android.graphics.Typeface;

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

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;

public class AnalyticsChartHelper {

    // Pink Luxury - Rose Gold palette
    private static final int PINK = Color.rgb(217, 87, 145);
    private static final int LIGHT_PINK = Color.rgb(244, 166, 199);
    private static final int ROSE = Color.rgb(190, 65, 120);
    private static final int GOLD = Color.rgb(230, 183, 112);
    private static final int PURPLE = Color.rgb(165, 105, 155);
    private static final int TEXT = Color.rgb(113, 54, 79);
    private static final int MUTED = Color.rgb(177, 138, 157);

    private static final int[] PIE_COLORS = {
            Color.rgb(217, 87, 145),
            Color.rgb(244, 166, 199),
            Color.rgb(190, 65, 120),
            Color.rgb(230, 183, 112),
            Color.rgb(165, 105, 155),
            Color.rgb(245, 204, 220),
            Color.rgb(220, 133, 173),
            Color.rgb(190, 145, 164)
    };

    private AnalyticsChartHelper() {
    }

    // =========================
    // PIE CHART
    // =========================

    public static void setupPieChart(PieChart chart) {
        if (chart == null) return;

        chart.setUsePercentValues(true);
        chart.setDrawHoleEnabled(true);
        chart.setHoleRadius(64f);
        chart.setTransparentCircleRadius(69f);

        chart.setHoleColor(Color.WHITE);
        chart.setTransparentCircleColor(Color.rgb(255, 235, 244));
        chart.setTransparentCircleAlpha(180);

        chart.setDrawCenterText(true);
        chart.setCenterText("CHI TIÊU");
        chart.setCenterTextSize(13f);
        chart.setCenterTextColor(TEXT);
        chart.setCenterTextTypeface(Typeface.DEFAULT_BOLD);

        chart.setDrawEntryLabels(false);
        chart.setRotationEnabled(true);
        chart.setHighlightPerTapEnabled(true);
        chart.setRotationAngle(270f);

        chart.setNoDataText("Chưa có dữ liệu chi tiêu");
        chart.setNoDataTextColor(MUTED);

        Description description = new Description();
        description.setText("");
        chart.setDescription(description);

        Legend legend = chart.getLegend();
        legend.setEnabled(true);
        legend.setVerticalAlignment(Legend.LegendVerticalAlignment.BOTTOM);
        legend.setHorizontalAlignment(Legend.LegendHorizontalAlignment.CENTER);
        legend.setOrientation(Legend.LegendOrientation.HORIZONTAL);
        legend.setDrawInside(false);
        legend.setTextColor(TEXT);
        legend.setTextSize(10f);
        legend.setForm(Legend.LegendForm.CIRCLE);
        legend.setFormSize(9f);
        legend.setXEntrySpace(12f);
        legend.setYEntrySpace(6f);

        chart.setExtraOffsets(8f, 10f, 8f, 8f);
        chart.animateY(900);
        chart.invalidate();
    }

    public static List<PieEntry> createPieEntries(
            List<String> labels,
            List<Float> values
    ) {
        List<PieEntry> entries = new ArrayList<>();

        if (labels == null || values == null) {
            return entries;
        }

        int size = Math.min(labels.size(), values.size());

        for (int i = 0; i < size; i++) {
            Float value = values.get(i);

            if (value != null && value > 0) {
                String label = labels.get(i);

                if (label == null || label.trim().isEmpty()) {
                    label = "Khác";
                }

                entries.add(new PieEntry(value, label));
            }
        }

        return entries;
    }

    public static void showPieChart(
            PieChart chart,
            List<PieEntry> entries
    ) {
        if (chart == null) return;

        if (entries == null || entries.isEmpty()) {
            chart.clear();
            chart.setNoDataText("Chưa có dữ liệu chi tiêu");
            chart.invalidate();
            return;
        }

        PieDataSet dataSet = new PieDataSet(entries, "");

        dataSet.setColors(PIE_COLORS);
        dataSet.setSliceSpace(3f);
        dataSet.setSelectionShift(8f);
        dataSet.setValueTextSize(10f);
        dataSet.setValueTextColor(Color.WHITE);
        dataSet.setValueTypeface(Typeface.DEFAULT_BOLD);
        dataSet.setYValuePosition(PieDataSet.ValuePosition.INSIDE_SLICE);

        dataSet.setValueFormatter(new ValueFormatter() {
            private final DecimalFormat format =
                    new DecimalFormat("0.#'%'");

            @Override
            public String getFormattedValue(float value) {
                return format.format(value);
            }
        });

        PieData data = new PieData(dataSet);

        chart.setData(data);
        chart.setCenterText("CHI TIÊU");
        chart.highlightValues(null);
        chart.animateY(1000);
        chart.invalidate();
    }

    // =========================
    // BAR CHART
    // =========================

    public static void setupBarChart(BarChart chart) {
        if (chart == null) return;

        chart.setDrawBarShadow(false);
        chart.setDrawValueAboveBar(true);
        chart.setPinchZoom(false);
        chart.setScaleEnabled(false);
        chart.setDoubleTapToZoomEnabled(false);
        chart.setHighlightFullBarEnabled(false);

        chart.setNoDataText("Chưa có dữ liệu thu chi");
        chart.setNoDataTextColor(MUTED);

        Description description = new Description();
        description.setText("");
        chart.setDescription(description);

        chart.setDrawGridBackground(false);
        chart.setDrawBorders(false);
        chart.setExtraOffsets(5f, 12f, 12f, 8f);

        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setDrawAxisLine(false);
        xAxis.setTextColor(MUTED);
        xAxis.setTextSize(10f);
        xAxis.setGranularity(1f);
        xAxis.setAvoidFirstLastClipping(true);

        YAxis leftAxis = chart.getAxisLeft();
        leftAxis.setDrawGridLines(true);
        leftAxis.setGridColor(Color.rgb(247, 225, 235));
        leftAxis.setGridLineWidth(1f);
        leftAxis.setDrawAxisLine(false);
        leftAxis.setTextColor(MUTED);
        leftAxis.setTextSize(9f);
        leftAxis.setAxisMinimum(0f);

        leftAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                if (value >= 1_000_000) {
                    return String.format("%.1ftr", value / 1_000_000f);
                }

                if (value >= 1_000) {
                    return String.format("%.0fk", value / 1_000f);
                }

                return String.valueOf((int) value);
            }
        });

        YAxis rightAxis = chart.getAxisRight();
        rightAxis.setEnabled(false);

        Legend legend = chart.getLegend();
        legend.setEnabled(true);
        legend.setTextColor(TEXT);
        legend.setTextSize(10f);
        legend.setForm(Legend.LegendForm.CIRCLE);
        legend.setFormSize(9f);
        legend.setXEntrySpace(14f);
        legend.setVerticalAlignment(Legend.LegendVerticalAlignment.BOTTOM);
        legend.setHorizontalAlignment(Legend.LegendHorizontalAlignment.CENTER);
        legend.setOrientation(Legend.LegendOrientation.HORIZONTAL);

        chart.animateY(900);
        chart.invalidate();
    }

    public static List<BarEntry> createBarEntries(List<Float> values) {
        List<BarEntry> entries = new ArrayList<>();

        if (values == null) {
            return entries;
        }

        for (int i = 0; i < values.size(); i++) {
            Float value = values.get(i);

            if (value != null) {
                entries.add(new BarEntry(i, Math.max(0f, value)));
            }
        }

        return entries;
    }

    public static void showBarChart(
            BarChart chart,
            List<BarEntry> entries,
            List<String> labels,
            String label
    ) {
        if (chart == null) return;

        if (entries == null || entries.isEmpty()) {
            chart.clear();
            chart.setNoDataText("Chưa có dữ liệu thu chi");
            chart.invalidate();
            return;
        }

        BarDataSet dataSet = new BarDataSet(entries, label);

        dataSet.setColor(PINK);
        dataSet.setHighLightColor(GOLD);
        dataSet.setValueTextColor(TEXT);
        dataSet.setValueTextSize(9f);
        dataSet.setValueTypeface(Typeface.DEFAULT_BOLD);
        dataSet.setHighLightAlpha(100);

        dataSet.setValueFormatter(new ValueFormatter() {
            private final DecimalFormat format =
                    new DecimalFormat("#,##0");

            @Override
            public String getFormattedValue(float value) {
                if (value >= 1_000_000) {
                    return String.format("%.1ftr", value / 1_000_000f);
                }

                if (value >= 1_000) {
                    return String.format("%.0fk", value / 1_000f);
                }

                return format.format(value);
            }
        });

        BarData data = new BarData(dataSet);
        data.setBarWidth(0.55f);

        chart.setData(data);

        if (labels != null && !labels.isEmpty()) {
            chart.getXAxis().setValueFormatter(
                    new IndexAxisValueFormatter(labels)
            );
            chart.getXAxis().setLabelCount(labels.size());
        }

        chart.getXAxis().setAxisMinimum(-0.5f);
        chart.getXAxis().setAxisMaximum(entries.size() - 0.5f);

        chart.getAxisLeft().setAxisMinimum(0f);

        chart.setFitBars(true);
        chart.setVisibleXRangeMaximum(8f);
        chart.moveViewToX(0f);

        chart.animateY(1000);
        chart.invalidate();
    }

    // =========================
    // FORMAT MONEY
    // =========================

    public static String formatMoney(float amount) {
        if (amount >= 1_000_000) {
            return String.format("%.1f triệu", amount / 1_000_000f);
        }

        if (amount >= 1_000) {
            return String.format("%.0f nghìn", amount / 1_000f);
        }

        return String.format("%.0f đ", amount);
    }
}
