package com.ptuddd.cowallet.profile;

import com.ptuddd.cowallet.core.model.UserProfile;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.PATCH;
import retrofit2.http.Query;

/**
 * Retrofit API cho chức năng Hồ sơ cá nhân & Số tài khoản ngân hàng (profile/).
 */
public interface ProfileApi {

    @GET("rest/v1/profiles")
    Call<List<UserProfile>> getProfile(@Query("id") String idFilter);

    @PATCH("rest/v1/profiles")
    Call<List<UserProfile>> updateProfile(
            @Query("id") String idFilter,
            @Header("Prefer") String prefer,
            @Body Map<String, Object> fields
    );
}
