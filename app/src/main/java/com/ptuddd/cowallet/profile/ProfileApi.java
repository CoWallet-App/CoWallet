package com.ptuddd.cowallet.profile;

import com.ptuddd.cowallet.core.model.UserProfile;

import java.util.List;
import java.util.Map;

import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ProfileApi {

    @GET("rest/v1/profiles")
    Call<List<UserProfile>> getProfile(@Query("id") String idFilter);

    @POST("rest/v1/profiles")
    Call<List<UserProfile>> upsertProfile(
            @Header("Prefer") String prefer,
            @Body Map<String, Object> fields
    );

    @PATCH("rest/v1/profiles")
    Call<List<UserProfile>> updateProfile(
            @Query("id") String idFilter,
            @Header("Prefer") String prefer,
            @Body Map<String, Object> fields
    );

    @POST("storage/v1/object/avatars/{filePath}")
    Call<ResponseBody> uploadAvatar(
            @Path(value = "filePath", encoded = true) String filePath,
            @Header("x-upsert") String upsert,
            @Body RequestBody fileBody
    );
}
