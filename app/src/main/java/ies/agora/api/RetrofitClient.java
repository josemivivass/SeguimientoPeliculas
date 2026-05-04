package ies.agora.api;

import okhttp3.HttpUrl;
import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import java.io.IOException;

public class RetrofitClient {
    private static final String BASE_URL = "https://api.themoviedb.org/3/";
    private static final String BEARER_TOKEN = "eyJhbGciOiJIUzI1NiJ9.eyJhdWQiOiI5ZmEwYjcxZjA0YmNhYjNmZmIwMWNkYWE3ZjJiNTQwNyIsIm5iZiI6MTc3MjE5NTY2Ni41ODIsInN1YiI6IjY5YTE4ZjUyNTQ2NWQ5N2FkYWYxZDEyZCIsInNjb3BlcyI6WyJhcGlfcmVhZCJdLCJ2ZXJzaW9uIjoxfQ.DFGrCWzIm5-VRq7HvLwNX71g-Nu1g4M5xrQ5ZnJ0wqc";
    private static Retrofit retrofit = null;

    private static String currentLanguage = "es-ES";
    public static void setLanguage(String lang) { currentLanguage = lang; }

    public static TMDBApiService getService() {
        if (retrofit == null) {
            OkHttpClient client = new OkHttpClient.Builder().addInterceptor(new Interceptor() {
                @Override
                public Response intercept(Chain chain) throws IOException {
                    HttpUrl originalUrl = chain.request().url();
                    HttpUrl newUrl = originalUrl.newBuilder()
                            .addQueryParameter("language", currentLanguage)
                            .build();

                    Request newRequest = chain.request().newBuilder()
                            .url(newUrl)
                            .addHeader("Authorization", "Bearer " + BEARER_TOKEN)
                            .build();
                    return chain.proceed(newRequest);
                }
            }).build();

            retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit.create(TMDBApiService.class);
    }
}