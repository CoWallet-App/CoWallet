package com.ptuddd.cowallet.category;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.databinding.ItemCategoryBinding;
import com.ptuddd.cowallet.databinding.ItemCategoryHeaderBinding;
import com.ptuddd.cowallet.transaction.data.M2Category;
import com.ptuddd.cowallet.transaction.data.M2FormatUtils;

import java.util.ArrayList;
import java.util.List;

public class CategoryAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public static final int TYPE_HEADER = 0;
    public static final int TYPE_ITEM = 1;

    public interface OnCategoryActionListener {
        void onDelete(M2Category category);
    }

    private static class Row {
        final int type;
        final String headerTitle;
        final M2Category category;

        Row(String headerTitle) {
            this.type = TYPE_HEADER;
            this.headerTitle = headerTitle;
            this.category = null;
        }

        Row(M2Category category) {
            this.type = TYPE_ITEM;
            this.headerTitle = null;
            this.category = category;
        }
    }

    private final List<Row> rows = new ArrayList<>();
    private final OnCategoryActionListener listener;

    public CategoryAdapter(OnCategoryActionListener listener) {
        this.listener = listener;
    }

    public boolean isHeader(int position) {
        return position >= 0 && position < rows.size() && rows.get(position).type == TYPE_HEADER;
    }

    public void submitList(List<M2Category> newItems) {
        rows.clear();
        if (newItems != null && !newItems.isEmpty()) {
            List<M2Category> defaults = new ArrayList<>();
            List<M2Category> customs = new ArrayList<>();
            for (M2Category c : newItems) {
                if (c.isDefault || c.userId == null) {
                    defaults.add(c);
                } else {
                    customs.add(c);
                }
            }
            if (!defaults.isEmpty()) {
                rows.add(new Row("Danh mục mặc định (" + defaults.size() + ")"));
                for (M2Category c : defaults) {
                    rows.add(new Row(c));
                }
            }
            if (!customs.isEmpty()) {
                rows.add(new Row("Danh mục tự tạo (" + customs.size() + ")"));
                for (M2Category c : customs) {
                    rows.add(new Row(c));
                }
            }
        }
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return rows.get(position).type;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_HEADER) {
            return new HeaderViewHolder(ItemCategoryHeaderBinding.inflate(inflater, parent, false));
        }
        return new ItemViewHolder(ItemCategoryBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Row row = rows.get(position);
        if (holder instanceof HeaderViewHolder) {
            ((HeaderViewHolder) holder).binding.tvCategorySectionTitle.setText(row.headerTitle);
        } else if (holder instanceof ItemViewHolder && row.category != null) {
            ((ItemViewHolder) holder).bind(row.category);
        }
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    static class HeaderViewHolder extends RecyclerView.ViewHolder {
        final ItemCategoryHeaderBinding binding;

        HeaderViewHolder(ItemCategoryHeaderBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    class ItemViewHolder extends RecyclerView.ViewHolder {
        private final ItemCategoryBinding binding;

        ItemViewHolder(ItemCategoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(M2Category category) {
            Context ctx = binding.getRoot().getContext();
            GradientDrawable dot = new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            dot.setColor(M2FormatUtils.safeParseColor(
                    category.color, ContextCompat.getColor(ctx, R.color.m2_primary)));
            binding.viewColorDot.setBackground(dot);

            binding.tvName.setText(category.name);
            if (category.isDefault || category.userId == null) {
                binding.btnDelete.setVisibility(View.GONE);
            } else {
                binding.btnDelete.setVisibility(View.VISIBLE);
                binding.btnDelete.setOnClickListener(v -> {
                    if (listener != null) {
                        listener.onDelete(category);
                    }
                });
            }
        }
    }
}
