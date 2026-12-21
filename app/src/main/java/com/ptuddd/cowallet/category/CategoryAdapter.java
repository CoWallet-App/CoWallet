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
import com.ptuddd.cowallet.transaction.data.M2Category;
import com.ptuddd.cowallet.transaction.data.M2FormatUtils;

import java.util.ArrayList;
import java.util.List;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.ViewHolder> {

    public interface OnCategoryActionListener {
        void onDelete(M2Category category);
    }

    private final List<M2Category> items = new ArrayList<>();
    private final OnCategoryActionListener listener;

    public CategoryAdapter(OnCategoryActionListener listener) {
        this.listener = listener;
    }

    public void submitList(List<M2Category> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemCategoryBinding binding = ItemCategoryBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemCategoryBinding binding;

        ViewHolder(ItemCategoryBinding binding) {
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
                binding.tvBadgeDefault.setVisibility(View.VISIBLE);
                binding.btnDelete.setVisibility(View.GONE);
            } else {
                binding.tvBadgeDefault.setVisibility(View.GONE);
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
