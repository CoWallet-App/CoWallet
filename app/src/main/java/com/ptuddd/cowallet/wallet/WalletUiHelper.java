package com.ptuddd.cowallet.wallet;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.core.content.ContextCompat;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.ptuddd.cowallet.R;
import com.ptuddd.cowallet.core.model.Wallet;
import com.ptuddd.cowallet.core.utils.CurrencyUtils;
import com.ptuddd.cowallet.databinding.DialogWalletPickerBinding;
import com.ptuddd.cowallet.databinding.ItemWalletPickerBinding;
import com.ptuddd.cowallet.wallet.manage.WalletRepository;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;

/**
 * Tiện ích giao diện dùng chung cho cụm Ví tiền & Tiết kiệm (Module 1):
 * định dạng số tiền phân cách nghìn realtime, đồng bộ icon/màu ví và BottomSheet chọn ví.
 */
public final class WalletUiHelper {

    public interface OnWalletPickedListener {
        void onWalletPicked(Wallet wallet, int index);
    }

    private static final DecimalFormat GROUPING_FORMAT;

    static {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.forLanguageTag("vi-VN"));
        symbols.setGroupingSeparator('.');
        GROUPING_FORMAT = new DecimalFormat("#,###", symbols);
    }

    private WalletUiHelper() {
    }

    public static String formatGrouping(long amount) {
        return GROUPING_FORMAT.format(Math.max(0L, amount));
    }

    public static int resolveWalletIcon(String type) {
        if (WalletRepository.TYPE_BANK.equals(type)) {
            return R.drawable.ic_wallet_bank;
        }
        if (WalletRepository.TYPE_EWALLET.equals(type)) {
            return R.drawable.ic_wallet_ewallet;
        }
        return R.drawable.ic_wallet_cash;
    }

    public static int resolveWalletColor(Context context, String colorHex) {
        if (colorHex != null && !colorHex.trim().isEmpty()) {
            try {
                return Color.parseColor(colorHex.trim());
            } catch (IllegalArgumentException ignored) {
            }
        }
        return ContextCompat.getColor(context, R.color.cw_primary);
    }

    public static int adjustAlpha(int color, float factor) {
        int alpha = Math.round(255 * factor);
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    public static void bindWalletIcon(Context context, FrameLayout iconBg, ImageView iconView, Wallet wallet) {
        int iconRes = resolveWalletIcon(wallet.type);
        int accentColor = resolveWalletColor(context, wallet.colorHex);
        iconView.setImageResource(iconRes);
        iconBg.setBackgroundTintList(ColorStateList.valueOf(adjustAlpha(accentColor, 0.16f)));
        iconView.setImageTintList(ColorStateList.valueOf(accentColor));
    }

    public static void attachThousandFormatter(EditText editText, Runnable onAfterChange) {
        editText.addTextChangedListener(new TextWatcher() {
            private boolean selfChange = false;

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (selfChange) {
                    return;
                }
                selfChange = true;
                String raw = s.toString();
                String digits = raw.replaceAll("\\D", "");
                if (digits.isEmpty()) {
                    if (!raw.isEmpty()) {
                        s.clear();
                    }
                } else {
                    try {
                        long val = Long.parseLong(digits);
                        String formatted = formatGrouping(val);
                        if (!formatted.equals(raw)) {
                            s.replace(0, s.length(), formatted);
                        }
                    } catch (NumberFormatException ignored) {
                    }
                }
                selfChange = false;
                if (onAfterChange != null) {
                    onAfterChange.run();
                }
            }
        });
    }

    public static void makeBottomSheetTransparent(BottomSheetDialog dialog) {
        dialog.setOnShowListener(d -> {
            View sheet = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (sheet != null) {
                sheet.setBackgroundColor(Color.TRANSPARENT);
            }
        });
    }

    public static void showWalletPickerSheet(
            Context context,
            String title,
            List<Wallet> wallets,
            String selectedWalletId,
            OnWalletPickedListener listener
    ) {
        if (wallets == null || wallets.isEmpty()) {
            return;
        }
        BottomSheetDialog dialog = new BottomSheetDialog(context);
        DialogWalletPickerBinding binding = DialogWalletPickerBinding.inflate(LayoutInflater.from(context));
        binding.tvWalletPickerTitle.setText(title);

        LayoutInflater inflater = LayoutInflater.from(context);
        for (int i = 0; i < wallets.size(); i++) {
            final int index = i;
            Wallet wallet = wallets.get(i);
            ItemWalletPickerBinding itemBinding = ItemWalletPickerBinding.inflate(
                    inflater,
                    binding.llWalletPickerItems,
                    false
            );
            itemBinding.tvPickerWalletName.setText(wallet.name);
            itemBinding.tvPickerWalletBalance.setText("Số dư: " + CurrencyUtils.formatVnd(wallet.balance));
            bindWalletIcon(context, itemBinding.flPickerWalletIconBg, itemBinding.imgPickerWalletIcon, wallet);

            boolean isSelected = selectedWalletId != null && selectedWalletId.equals(wallet.id);
            itemBinding.getRoot().setSelected(isSelected);
            itemBinding.imgPickerWalletCheck.setVisibility(isSelected ? View.VISIBLE : View.GONE);

            itemBinding.getRoot().setOnClickListener(v -> {
                dialog.dismiss();
                if (listener != null) {
                    listener.onWalletPicked(wallet, index);
                }
            });
            binding.llWalletPickerItems.addView(itemBinding.getRoot());
        }

        dialog.setContentView(binding.getRoot());
        makeBottomSheetTransparent(dialog);
        dialog.show();
    }
}
