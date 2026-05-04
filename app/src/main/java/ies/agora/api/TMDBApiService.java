package ies.agora.api;

import ies.agora.model.MediaDetail;
import ies.agora.model.MediaResponse;
import ies.agora.model.VideoResponse;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface TMDBApiService {
    @GET("movie/popular")
    Call<MediaResponse> getPopularMovies(@Query("page") int page);

    @GET("tv/popular")
    Call<MediaResponse> getPopularTV(@Query("page") int page);

    @GET("{type}/{id}/videos")
    Call<VideoResponse> getVideos(@Path("type") String type, @Path("id") int id);

    @GET("{type}/{id}")
    Call<MediaDetail> getDetails(@Path("type") String type, @Path("id") int id);

    @GET("search/movie")
    Call<MediaResponse> searchMovies(@Query("query") String query);

    @GET("search/tv")
    Call<MediaResponse> searchTV(@Query("query") String query);

    @GET("{type}/{id}/recommendations")
    Call<MediaResponse> getRecommendations(@Path("type") String type, @Path("id") int id);
}