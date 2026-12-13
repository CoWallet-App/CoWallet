package com.ptuddd.cowallet.core.utils;

/**
 * Tập trung tất cả khóa Intent extra khi chuyển màn hình giữa các module.
 * Mỗi thành viên chỉ thêm hằng số vào đúng vùng M1..M4 của mình để tránh Git conflict.
 */
public final class NavConstants {

    private NavConstants() {
    }

    // ========== M1 EXTRAS (TV1: auth/, profile/, wallet/, saving_goal/) ==========
    public static final String EXTRA_WALLET_ID = "extra_wallet_id";
    public static final String EXTRA_SAVING_GOAL_ID = "extra_saving_goal_id";


    // ========== M2 EXTRAS (TV2: dashboard/, transaction/, category/, calendar/) ==========
    public static final String EXTRA_TRANSACTION_ID = "extra_transaction_id";
    public static final String EXTRA_SELECTED_DATE = "extra_selected_date";


    // ========== M3 EXTRAS (TV3: group/) ==========
    public static final String EXTRA_GROUP_ID = "extra_group_id";


    // ========== M4 EXTRAS (TV4: budget/, analytics/, utility/) ==========
    public static final String EXTRA_BUDGET_ID = "extra_budget_id";

}
