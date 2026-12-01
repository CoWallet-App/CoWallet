package com.ptuddd.cowallet.core.network;

/**
 * Callback chuẩn dùng chung giữa Repository và UI (Activity/Fragment) ở cả 4 module.
 */
public interface ResultCallback<T> {
    void onSuccess(T data);

    void onError(String message);
}
