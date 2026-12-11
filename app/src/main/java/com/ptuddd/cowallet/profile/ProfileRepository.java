package com.ptuddd.cowallet.profile;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.ptuddd.cowallet.auth.AuthErrorParser;
import com.ptuddd.cowallet.core.config.SupabaseConfig;
import com.ptuddd.cowallet.core.model.UserProfile;
import com.ptuddd.cowallet.core.network.ApiClient;
import com.ptuddd.cowallet.core.network.ResultCallback;
import com.ptuddd.cowallet.core.session.SessionManager;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProfileRepository {

    private static final int MAX_AVATAR_DIMENSION = 512;
    private static final int AVATAR_JPEG_QUALITY = 82;
    private static final ExecutorService IO_EXECUTOR = Executors.newSingleThreadExecutor();

    private final Context appContext;
    private final ProfileApi api;
    private final SessionManager sessionManager;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public ProfileRepository(Context context) {
        this.appContext = context.getApplicationContext();
        this.api = ApiClient.getRetrofit(appContext).create(ProfileApi.class);
        this.sessionManager = SessionManager.getInstance(appContext);
    }

    public void getMyProfile(ResultCallback<UserProfile> callback) {
        String userId = sessionManager.getUserId();
        if (userId == null || userId.isEmpty()) {
            callback.onError("Vui lòng đăng nhập để xem hồ sơ");
            return;
        }
        getProfileById(userId, new ResultCallback<UserProfile>() {
            @Override
            public void onSuccess(UserProfile profile) {
                sessionManager.saveProfileCache(
                        profile.fullName,
                        profile.avatarUrl,
                        profile.phone,
                        profile.bankName,
                        profile.bankAccountNo
                );
                callback.onSuccess(profile);
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }

    public void getProfileById(String userId, ResultCallback<UserProfile> callback) {
        api.getProfile("eq." + userId).enqueue(new Callback<List<UserProfile>>() {
            @Override
            public void onResponse(@NonNull Call<List<UserProfile>> call, @NonNull Response<List<UserProfile>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    callback.onSuccess(response.body().get(0));
                } else if (response.isSuccessful()) {
                    UserProfile fallback = new UserProfile();
                    fallback.id = userId;
                    fallback.email = sessionManager.getUserEmail();
                    fallback.fullName = sessionManager.getUserName();
                    callback.onSuccess(fallback);
                } else {
                    callback.onError(AuthErrorParser.parse(response, "Không tải được hồ sơ"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<UserProfile>> call, @NonNull Throwable t) {
                callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
            }
        });
    }

    public void updateMyProfile(
            String fullName,
            String phone,
            String bankName,
            String bankAccountNo,
            String avatarUrl,
            ResultCallback<UserProfile> callback
    ) {
        String userId = sessionManager.getUserId();
        if (userId == null || userId.isEmpty()) {
            callback.onError("Vui lòng đăng nhập trước khi cập nhật hồ sơ");
            return;
        }

        String normalizedName = fullName != null ? fullName.trim() : "";
        String normalizedPhone = ProfileValidator.normalizePhone(phone);
        String normalizedBank = bankName != null ? bankName.trim() : "";
        String normalizedAccount = ProfileValidator.normalizeBankAccount(bankAccountNo);
        String normalizedAvatar = (avatarUrl != null && !avatarUrl.trim().isEmpty())
                ? avatarUrl.trim()
                : null;

        Map<String, Object> fields = new HashMap<>();
        fields.put("id", userId);
        fields.put("email", sessionManager.getUserEmail());
        fields.put("full_name", normalizedName);
        fields.put("phone", normalizedPhone);
        fields.put("bank_name", normalizedBank);
        fields.put("bank_account_no", normalizedAccount);
        fields.put("avatar_url", normalizedAvatar);

        api.upsertProfile("resolution=merge-duplicates,return=representation", fields)
                .enqueue(new Callback<List<UserProfile>>() {
                    @Override
                    public void onResponse(@NonNull Call<List<UserProfile>> call, @NonNull Response<List<UserProfile>> response) {
                        if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                            UserProfile updated = response.body().get(0);
                            sessionManager.saveProfileCache(
                                    updated.fullName != null ? updated.fullName : normalizedName,
                                    updated.avatarUrl,
                                    updated.phone,
                                    updated.bankName,
                                    updated.bankAccountNo
                            );
                            callback.onSuccess(updated);
                        } else {
                            callback.onError(AuthErrorParser.parse(response, "Cập nhật hồ sơ thất bại"));
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<List<UserProfile>> call, @NonNull Throwable t) {
                        callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
                    }
                });
    }

    public void uploadAvatar(Uri imageUri, ResultCallback<String> callback) {
        String userId = sessionManager.getUserId();
        if (userId == null || userId.isEmpty()) {
            callback.onError("Vui lòng đăng nhập để tải ảnh đại diện");
            return;
        }

        IO_EXECUTOR.execute(() -> {
            byte[] jpegBytes = compressImageToJpeg(imageUri);
            if (jpegBytes == null || jpegBytes.length == 0) {
                mainHandler.post(() -> callback.onError("Không đọc được tệp ảnh đã chọn"));
                return;
            }

            String filePath = userId + "/avatar_" + System.currentTimeMillis() + ".jpg";
            RequestBody requestBody = RequestBody.create(jpegBytes, MediaType.parse("image/jpeg"));

            api.uploadAvatar(filePath, "true", requestBody).enqueue(new Callback<ResponseBody>() {
                @Override
                public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                    if (response.isSuccessful()) {
                        String publicUrl = SupabaseConfig.getBaseUrl()
                                + "storage/v1/object/public/avatars/"
                                + filePath;
                        callback.onSuccess(publicUrl);
                    } else {
                        callback.onError(AuthErrorParser.parse(response, "Tải ảnh đại diện thất bại"));
                    }
                }

                @Override
                public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                    callback.onError(t.getMessage() != null ? t.getMessage() : "Lỗi kết nối mạng");
                }
            });
        });
    }

    private byte[] compressImageToJpeg(Uri imageUri) {
        Bitmap decoded = null;
        Bitmap rotated = null;
        Bitmap scaled = null;
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream boundsStream = appContext.getContentResolver().openInputStream(imageUri)) {
                if (boundsStream == null) {
                    return null;
                }
                BitmapFactory.decodeStream(boundsStream, null, bounds);
            }

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return null;
            }

            BitmapFactory.Options decodeOptions = new BitmapFactory.Options();
            decodeOptions.inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight);
            try (InputStream decodeStream = appContext.getContentResolver().openInputStream(imageUri)) {
                if (decodeStream == null) {
                    return null;
                }
                decoded = BitmapFactory.decodeStream(decodeStream, null, decodeOptions);
            }
            if (decoded == null) {
                return null;
            }

            int orientation = readExifOrientation(imageUri);
            rotated = applyExifRotation(decoded, orientation);
            if (rotated != decoded) {
                decoded.recycle();
                decoded = null;
            }

            scaled = scaleDown(rotated);
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            scaled.compress(Bitmap.CompressFormat.JPEG, AVATAR_JPEG_QUALITY, output);
            return output.toByteArray();
        } catch (Exception e) {
            return null;
        } finally {
            if (scaled != null && scaled != rotated) {
                scaled.recycle();
            }
            if (rotated != null) {
                rotated.recycle();
            }
            if (decoded != null) {
                decoded.recycle();
            }
        }
    }

    private int calculateInSampleSize(int width, int height) {
        int inSampleSize = 1;
        int maxSide = Math.max(width, height);
        while ((maxSide / (inSampleSize * 2)) >= MAX_AVATAR_DIMENSION) {
            inSampleSize *= 2;
        }
        return inSampleSize;
    }

    private int readExifOrientation(Uri imageUri) {
        try (InputStream exifStream = appContext.getContentResolver().openInputStream(imageUri)) {
            if (exifStream == null) {
                return ExifInterface.ORIENTATION_NORMAL;
            }
            ExifInterface exif = new ExifInterface(exifStream);
            return exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
        } catch (Exception e) {
            return ExifInterface.ORIENTATION_NORMAL;
        }
    }

    private Bitmap applyExifRotation(Bitmap source, int orientation) {
        Matrix matrix = new Matrix();
        switch (orientation) {
            case ExifInterface.ORIENTATION_ROTATE_90:
                matrix.postRotate(90f);
                break;
            case ExifInterface.ORIENTATION_ROTATE_180:
                matrix.postRotate(180f);
                break;
            case ExifInterface.ORIENTATION_ROTATE_270:
                matrix.postRotate(270f);
                break;
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                matrix.preScale(-1f, 1f);
                break;
            case ExifInterface.ORIENTATION_FLIP_VERTICAL:
                matrix.preScale(1f, -1f);
                break;
            default:
                return source;
        }
        return Bitmap.createBitmap(source, 0, 0, source.getWidth(), source.getHeight(), matrix, true);
    }

    private Bitmap scaleDown(Bitmap source) {
        int width = source.getWidth();
        int height = source.getHeight();
        int maxSide = Math.max(width, height);
        if (maxSide <= MAX_AVATAR_DIMENSION) {
            return source;
        }
        float ratio = (float) MAX_AVATAR_DIMENSION / maxSide;
        int targetW = Math.max(1, Math.round(width * ratio));
        int targetH = Math.max(1, Math.round(height * ratio));
        return Bitmap.createScaledBitmap(source, targetW, targetH, true);
    }
}
