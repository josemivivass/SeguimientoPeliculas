package ies.agora.repository;

import androidx.lifecycle.MutableLiveData;
import ies.agora.api.RetrofitClient;
import ies.agora.model.MediaDetail;
import ies.agora.model.MediaItem;
import ies.agora.model.MediaResponse;
import ies.agora.model.VideoResponse;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import java.util.List;

public class TMDBRepository {

    public void fetchMedia(String type, int page, MutableLiveData<List<MediaItem>> liveData, MutableLiveData<String> error) {
        Call<MediaResponse> call = type.equals("movie") ? RetrofitClient.getService().getPopularMovies(page) : RetrofitClient.getService().getPopularTV(page);
        call.enqueue(new Callback<MediaResponse>() {
            @Override
            public void onResponse(Call<MediaResponse> call, Response<MediaResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<MediaItem> results = response.body().getResults();
                    if (results != null) {
                        for (MediaItem item : results) item.setType(type);
                    }
                    liveData.setValue(results);
                } else {
                    error.setValue("Error de red");
                }
            }
            @Override
            public void onFailure(Call<MediaResponse> call, Throwable t) {
                error.setValue(t.getMessage());
            }
        });
    }

    public void fetchTrailerKey(String type, int id, MutableLiveData<String> liveData) {
        String safeType = (type != null && !type.isEmpty()) ? type : "movie";
        RetrofitClient.getService().getVideos(safeType, id).enqueue(new Callback<VideoResponse>() {
            @Override
            public void onResponse(Call<VideoResponse> call, Response<VideoResponse> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().getResults().isEmpty()) {
                    liveData.setValue(response.body().getResults().get(0).getKey());
                } else if (response.code() == 404) {
                    String fallback = safeType.equals("movie") ? "tv" : "movie";
                    RetrofitClient.getService().getVideos(fallback, id).enqueue(new Callback<VideoResponse>() {
                        @Override
                        public void onResponse(Call<VideoResponse> c, Response<VideoResponse> r) {
                            if (r.isSuccessful() && r.body() != null && !r.body().getResults().isEmpty()) {
                                liveData.setValue(r.body().getResults().get(0).getKey());
                            }
                        }
                        @Override
                        public void onFailure(Call<VideoResponse> c, Throwable t) {}
                    });
                }
            }
            @Override
            public void onFailure(Call<VideoResponse> call, Throwable t) {}
        });
    }

    public void fetchMediaDetail(String type, int id, MutableLiveData<MediaDetail> liveData) {
        String safeType = (type != null && !type.isEmpty()) ? type : "movie";
        RetrofitClient.getService().getDetails(safeType, id).enqueue(new Callback<MediaDetail>() {
            @Override
            public void onResponse(Call<MediaDetail> call, Response<MediaDetail> response) {
                if (response.isSuccessful() && response.body() != null) {
                    liveData.setValue(response.body());
                } else if (response.code() == 404) {
                    String fallback = safeType.equals("movie") ? "tv" : "movie";
                    RetrofitClient.getService().getDetails(fallback, id).enqueue(new Callback<MediaDetail>() {
                        @Override
                        public void onResponse(Call<MediaDetail> c, Response<MediaDetail> r) {
                            if (r.isSuccessful()) liveData.setValue(r.body());
                        }
                        @Override
                        public void onFailure(Call<MediaDetail> c, Throwable t) {}
                    });
                }
            }
            @Override
            public void onFailure(Call<MediaDetail> call, Throwable t) {}
        });
    }

    public void searchMedia(String type, String query, MutableLiveData<List<MediaItem>> liveData) {
        Call<MediaResponse> call = type.equals("movie") ? RetrofitClient.getService().searchMovies(query) : RetrofitClient.getService().searchTV(query);
        call.enqueue(new Callback<MediaResponse>() {
            @Override
            public void onResponse(Call<MediaResponse> call, Response<MediaResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<MediaItem> results = response.body().getResults();
                    if (results != null) {
                        for (MediaItem item : results) item.setType(type);
                    }
                    liveData.setValue(results);
                }
            }
            @Override
            public void onFailure(Call<MediaResponse> call, Throwable t) {}
        });
    }

    public void fetchRecommendations(String type, int id, MutableLiveData<List<MediaItem>> liveData) {
        String safeType = (type != null && !type.isEmpty()) ? type : "movie";
        RetrofitClient.getService().getRecommendations(safeType, id).enqueue(new Callback<MediaResponse>() {
            @Override
            public void onResponse(Call<MediaResponse> call, Response<MediaResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<MediaItem> results = response.body().getResults();
                    if (results != null) {
                        for (MediaItem item : results) item.setType(safeType);
                    }
                    liveData.setValue(results);
                } else if (response.code() == 404) {
                    String fallback = safeType.equals("movie") ? "tv" : "movie";
                    RetrofitClient.getService().getRecommendations(fallback, id).enqueue(new Callback<MediaResponse>() {
                        @Override
                        public void onResponse(Call<MediaResponse> c, Response<MediaResponse> r) {
                            if (r.isSuccessful() && r.body() != null) {
                                List<MediaItem> fallbackResults = r.body().getResults();
                                if (fallbackResults != null) {
                                    for (MediaItem item : fallbackResults) item.setType(fallback);
                                }
                                liveData.setValue(fallbackResults);
                            }
                        }
                        @Override
                        public void onFailure(Call<MediaResponse> c, Throwable t) {}
                    });
                }
            }
            @Override
            public void onFailure(Call<MediaResponse> call, Throwable t) {}
        });
    }
}