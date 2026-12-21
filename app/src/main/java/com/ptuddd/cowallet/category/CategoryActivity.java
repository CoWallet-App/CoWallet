package com.ptuddd.cowallet.category;

import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;

import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.core.session.SessionManager;
import com.ptuddd.cowallet.databinding.ActivityCategoryBinding;
import com.ptuddd.cowallet.databinding.DialogCategoryFormBinding;
import com.ptuddd.cowallet.transaction.data.M2Category;
import com.ptuddd.cowallet.transaction.data.TransactionRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CategoryActivity extends AppCompatActivity {
    private static final String[] COLOR_PRESETS = {
            "#FF628B", "#4A7EFF", "#FFB800", "#16A34A", "#7C3AED", "#EA580C"
    };

    private ActivityCategoryBinding binding;
    private TransactionRepository repository;
    private CategoryAdapter adapter;
    private String currentType = "EXPENSE";
    private String searchQuery = "";
    private final List<M2Category> allTypeCategories = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCategoryBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = new TransactionRepository(this);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        adapter = new CategoryAdapter(this::confirmDelete);
        GridLayoutManager gridLayoutManager = new GridLayoutManager(this, 2);
        gridLayoutManager.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                return adapter.isHeader(position) ? 2 : 1;
            }
        });
        binding.rvCategories.setLayoutManager(gridLayoutManager);
        binding.rvCategories.setAdapter(adapter);

        binding.toggleType.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) {
                return;
            }
            currentType = (checkedId == R.id.btnTypeIncome) ? "INCOME" : "EXPENSE";
            loadCategories();
        });

        binding.etSearchCategory.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s != null ? s.toString().trim() : "";
                applySearchFilter();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        binding.fabAdd.setOnClickListener(v -> showCreateDialog());
        loadCategories();
    }

    private void loadCategories() {
        binding.progressBar.setVisibility(View.VISIBLE);
        repository.getCategories(currentType, new TransactionRepository.DataCallback<List<M2Category>>() {
            @Override
            public void onSuccess(List<M2Category> data) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                binding.progressBar.setVisibility(View.GONE);
                allTypeCategories.clear();
                if (data != null) {
                    allTypeCategories.addAll(data);
                }
                applySearchFilter();
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(CategoryActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void applySearchFilter() {
        List<M2Category> filtered = new ArrayList<>();
        String q = searchQuery.toLowerCase(new Locale("vi", "VN"));
        for (M2Category c : allTypeCategories) {
            if (q.isEmpty() || (c.name != null && c.name.toLowerCase(new Locale("vi", "VN")).contains(q))) {
                filtered.add(c);
            }
        }
        adapter.submitList(filtered);
        binding.tvEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showCreateDialog() {
        DialogCategoryFormBinding dialogBinding = DialogCategoryFormBinding.inflate(getLayoutInflater());
        final String[] pickedColor = {COLOR_PRESETS[0]};
        dialogBinding.toggleDialogType.check("INCOME".equals(currentType) ? R.id.btnDialogIncome : R.id.btnDialogExpense);

        View[] colorViews = new View[COLOR_PRESETS.length];
        int sizePx = (int) (32 * getResources().getDisplayMetrics().density);
        int marginPx = (int) (8 * getResources().getDisplayMetrics().density);

        for (int i = 0; i < COLOR_PRESETS.length; i++) {
            final int index = i;
            View dot = new View(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(sizePx, sizePx);
            params.setMargins(0, 0, marginPx, 0);
            dot.setLayoutParams(params);
            colorViews[i] = dot;
            dot.setOnClickListener(v -> {
                pickedColor[0] = COLOR_PRESETS[index];
                renderColorDots(colorViews, pickedColor[0]);
            });
            dialogBinding.layoutColorPicker.addView(dot);
        }
        renderColorDots(colorViews, pickedColor[0]);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Thêm danh mục mới")
                .setView(dialogBinding.getRoot())
                .setPositiveButton("Thêm", null)
                .setNegativeButton("Hủy", null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = dialogBinding.etCategoryName.getText() != null
                    ? dialogBinding.etCategoryName.getText().toString().trim()
                    : "";
            if (name.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập tên danh mục", Toast.LENGTH_SHORT).show();
                return;
            }
            String userId = SessionManager.getInstance(this).getUserId();
            if (userId == null || userId.isEmpty()) {
                Toast.makeText(this, "Không tìm thấy phiên đăng nhập", Toast.LENGTH_SHORT).show();
                return;
            }
            String type = dialogBinding.toggleDialogType.getCheckedButtonId() == R.id.btnDialogIncome
                    ? "INCOME" : "EXPENSE";

            repository.createCategory(userId, name, type, pickedColor[0], new TransactionRepository.DataCallback<Void>() {
                @Override
                public void onSuccess(Void data) {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    dialog.dismiss();
                    if (!currentType.equals(type)) {
                        currentType = type;
                        binding.toggleType.check("INCOME".equals(type) ? R.id.btnTypeIncome : R.id.btnTypeExpense);
                    } else {
                        loadCategories();
                    }
                }

                @Override
                public void onError(String message) {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    Toast.makeText(CategoryActivity.this, message, Toast.LENGTH_SHORT).show();
                }
            });
        }));

        dialog.show();
    }

    private void renderColorDots(View[] views, String selectedHex) {
        int strokePx = (int) (3 * getResources().getDisplayMetrics().density);
        int strokeColor = ContextCompat.getColor(this, R.color.cw_text_primary);
        for (int i = 0; i < views.length; i++) {
            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.OVAL);
            bg.setColor(Color.parseColor(COLOR_PRESETS[i]));
            if (COLOR_PRESETS[i].equals(selectedHex)) {
                bg.setStroke(strokePx, strokeColor);
            }
            views[i].setBackground(bg);
        }
    }

    private void confirmDelete(M2Category category) {
        new AlertDialog.Builder(this)
                .setTitle("Xóa danh mục")
                .setMessage("Xóa danh mục \"" + category.name + "\"?")
                .setPositiveButton("Xóa", (dialog, which) ->
                        repository.deleteCategory(category.id, new TransactionRepository.DataCallback<Void>() {
                            @Override
                            public void onSuccess(Void data) {
                                if (isFinishing() || isDestroyed()) {
                                    return;
                                }
                                Toast.makeText(CategoryActivity.this, "Đã xóa danh mục", Toast.LENGTH_SHORT).show();
                                loadCategories();
                            }

                            @Override
                            public void onError(String message) {
                                if (isFinishing() || isDestroyed()) {
                                    return;
                                }
                                Toast.makeText(CategoryActivity.this, message, Toast.LENGTH_SHORT).show();
                            }
                        }))
                .setNegativeButton("Hủy", null)
                .show();
    }
}
