package com.ptuddd.cowallet.calendar;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.databinding.ItemCalendarDayBinding;
import com.ptuddd.cowallet.transaction.data.M2FormatUtils;

import java.util.ArrayList;
import java.util.List;

public class CalendarDayAdapter extends RecyclerView.Adapter<CalendarDayAdapter.ViewHolder> {

    public interface OnDayClickListener {
        void onDayClick(CalendarDayCell cell);
    }

    private final List<CalendarDayCell> cells = new ArrayList<>();
    private final OnDayClickListener listener;
    private String selectedDateKey = "";

    public CalendarDayAdapter(OnDayClickListener listener) {
        this.listener = listener;
    }

    public void submitData(List<CalendarDayCell> newCells, String selectedDateKey) {
        cells.clear();
        if (newCells != null) {
            cells.addAll(newCells);
        }
        this.selectedDateKey = selectedDateKey != null ? selectedDateKey : "";
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemCalendarDayBinding binding = ItemCalendarDayBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(cells.get(position));
    }

    @Override
    public int getItemCount() {
        return cells.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemCalendarDayBinding binding;

        ViewHolder(ItemCalendarDayBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(CalendarDayCell cell) {
            if (cell.day == 0) {
                binding.cardDay.setVisibility(View.INVISIBLE);
                binding.cardDay.setOnClickListener(null);
                return;
            }
            binding.cardDay.setVisibility(View.VISIBLE);
            binding.tvDayNumber.setText(String.valueOf(cell.day));

            boolean isSelected = cell.dateKey.equals(selectedDateKey);
            binding.cardDay.setBackgroundResource(
                    isSelected ? R.drawable.bg_m2_calendar_day_selected : R.drawable.bg_m2_calendar_day);

            if (cell.income > 0) {
                binding.tvDayIncome.setVisibility(View.VISIBLE);
                binding.tvDayIncome.setText("+" + M2FormatUtils.formatCompactVnd(cell.income));
            } else {
                binding.tvDayIncome.setVisibility(View.INVISIBLE);
            }

            if (cell.expense > 0) {
                binding.tvDayExpense.setVisibility(View.VISIBLE);
                binding.tvDayExpense.setText("-" + M2FormatUtils.formatCompactVnd(cell.expense));
            } else {
                binding.tvDayExpense.setVisibility(View.INVISIBLE);
            }

            binding.cardDay.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onDayClick(cell);
                }
            });
        }
    }
}
