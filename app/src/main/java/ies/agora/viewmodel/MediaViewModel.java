package ies.agora.viewmodel;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import ies.agora.api.RetrofitClient;
import ies.agora.db.TrackingEntity;
import ies.agora.model.Comment;
import ies.agora.model.MediaDetail;
import ies.agora.model.MediaItem;
import ies.agora.repository.TMDBRepository;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MediaViewModel extends AndroidViewModel {
    private final TMDBRepository repository = new TMDBRepository();

    private final MutableLiveData<List<MediaItem>> mediaList = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private final MutableLiveData<MediaItem> selectedMedia = new MutableLiveData<>();
    private final MutableLiveData<String> trailerKey = new MutableLiveData<>();
    private final MutableLiveData<MediaDetail> mediaDetail = new MutableLiveData<>();
    private final MutableLiveData<List<MediaItem>> searchResults = new MutableLiveData<>();
    private final MutableLiveData<List<MediaItem>> recommendations = new MutableLiveData<>();
    private final MutableLiveData<TrackingEntity> selectedTracking = new MutableLiveData<>();

    private int currentPage = 1;
    private String currentType = "movie";
    private boolean welcomeShown = false;

    private final FirebaseFirestore firestoreDb = FirebaseFirestore.getInstance();
    private final MutableLiveData<List<MediaItem>> firestorePendingList = new MutableLiveData<>();
    private final MutableLiveData<List<TrackingEntity>> firestoreTrackingList = new MutableLiveData<>();
    private final MutableLiveData<List<Comment>> commentsLive = new MutableLiveData<>();
    private final MutableLiveData<Integer> commentCount = new MutableLiveData<>(0);

    private ListenerRegistration pendingRegistration;
    private ListenerRegistration trackingRegistration;
    private ListenerRegistration commentsRegistration;
    private int currentCommentsMediaId = -1;

    public MediaViewModel(@NonNull Application application) {
        super(application);
    }

    private String getCurrentUserId() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user != null ? user.getUid() : "";
    }

    public boolean isWelcomeShown() { return welcomeShown; }
    public void setWelcomeShown(boolean shown) { this.welcomeShown = shown; }
    public LiveData<List<MediaItem>> getMediaList() { return mediaList; }
    public LiveData<String> getError() { return error; }
    public LiveData<MediaItem> getSelectedMedia() { return selectedMedia; }
    public LiveData<String> getTrailerKey() { return trailerKey; }
    public LiveData<MediaDetail> getMediaDetail() { return mediaDetail; }
    public String getCurrentType() { return currentType; }
    public LiveData<List<MediaItem>> getSearchResults() { return searchResults; }
    public LiveData<List<MediaItem>> getRecommendations() { return recommendations; }
    public LiveData<TrackingEntity> getSelectedTracking() { return selectedTracking; }

    public void clearMediaList() {
        currentPage = 1;
        mediaList.setValue(new ArrayList<>());
    }

    public void clearRecommendations() {
        recommendations.setValue(null);
    }

    public void clearPendingAndTracking() {
        if (pendingRegistration != null) {
            pendingRegistration.remove();
            pendingRegistration = null;
        }
        if (trackingRegistration != null) {
            trackingRegistration.remove();
            trackingRegistration = null;
        }
    }

    public void loadMedia(String type, boolean isRefresh) {
        if (isRefresh) currentPage++;
        else if (!currentType.equals(type)) {
            currentPage = 1;
            mediaList.setValue(new ArrayList<>());
        }
        currentType = type;

        MutableLiveData<List<MediaItem>> tempLive = new MutableLiveData<>();
        repository.fetchMedia(type, currentPage, tempLive, error);

        tempLive.observeForever(newItems -> {
            if (newItems != null) {
                List<MediaItem> currentList = mediaList.getValue();
                if (currentList != null) currentList.addAll(newItems);
                mediaList.postValue(currentList);
            }
        });
    }

    public void selectMedia(MediaItem item) {
        selectedMedia.setValue(item);
        trailerKey.setValue(null);
        mediaDetail.setValue(null);
        recommendations.setValue(null);
        repository.fetchTrailerKey(item.getType(), item.getId(), trailerKey);
        repository.fetchMediaDetail(item.getType(), item.getId(), mediaDetail);
        repository.fetchRecommendations(item.getType(), item.getId(), recommendations);
    }

    public void searchMedia(String type, String query) {
        repository.searchMedia(type, query, searchResults);
    }

    public void selectTracking(TrackingEntity tracking) {
        selectedTracking.setValue(tracking);
    }

    public void loadRecommendations(String type, int id) {
        repository.fetchRecommendations(type, id, recommendations);
    }

    public void saveToPendingFirestore(MediaItem item) {
        String uid = getCurrentUserId();
        if(uid.isEmpty()) return;
        Map<String, Object> data = new HashMap<>();
        data.put("tmdbId", item.getId());
        data.put("type", item.getType() != null ? item.getType() : currentType);
        data.put("title", item.getDisplayTitle());
        data.put("backdropPath", item.getBackdropPath());
        data.put("createdAt", FieldValue.serverTimestamp());

        firestoreDb.collection("users").document(uid).collection("pendientes").document(String.valueOf(item.getId())).set(data);
    }

    public void removeFromPendingFirestore(MediaItem item) {
        String uid = getCurrentUserId();
        if(uid.isEmpty()) return;
        firestoreDb.collection("users").document(uid).collection("pendientes").document(String.valueOf(item.getId())).delete();
    }

    public LiveData<List<MediaItem>> getFirestorePendingList() {
        String uid = getCurrentUserId();
        if(uid.isEmpty()) return firestorePendingList;

        if (pendingRegistration == null) {
            pendingRegistration = firestoreDb.collection("users").document(uid).collection("pendientes")
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .addSnapshotListener((value, errorLive) -> {
                        if (value != null) {
                            List<MediaItem> list = new ArrayList<>();
                            for (DocumentSnapshot doc : value.getDocuments()) {
                                MediaItem entity = new MediaItem();
                                Long tmdbId = doc.getLong("tmdbId");
                                if (tmdbId != null) {
                                    entity.setId(tmdbId.intValue());
                                }
                                String type = doc.getString("type");
                                entity.setType(type != null ? type : "movie");
                                entity.setTitle(doc.getString("title"));
                                entity.setBackdropPath(doc.getString("backdropPath"));
                                list.add(entity);
                            }

                            firestorePendingList.setValue(list);

                            for (MediaItem item : list) {
                                String safeType = item.getType();
                                RetrofitClient.getService().getDetails(safeType, item.getId()).enqueue(new Callback<MediaDetail>() {
                                    @Override
                                    public void onResponse(Call<MediaDetail> call, Response<MediaDetail> response) {
                                        if (response.isSuccessful() && response.body() != null) {
                                            String apiTitle = response.body().getTitle() != null ? response.body().getTitle() : response.body().getName();
                                            if (apiTitle != null && !apiTitle.isEmpty() && !apiTitle.equals(item.getDisplayTitle())) {
                                                item.setTitle(apiTitle);
                                                firestorePendingList.postValue(list);
                                            }
                                        }
                                    }
                                    @Override
                                    public void onFailure(Call<MediaDetail> call, Throwable t) {}
                                });
                            }
                        }
                    });
        }
        return firestorePendingList;
    }

    public void addComment(int mediaId, String text) {
        String uid = getCurrentUserId();
        if(uid.isEmpty() || text.trim().isEmpty()) return;
        firestoreDb.collection("users").document(uid).get().addOnSuccessListener(doc -> {
            String name = doc.contains("displayName") ? doc.getString("displayName") : "Usuario";
            Map<String, Object> comment = new HashMap<>();
            comment.put("authorUid", uid);
            comment.put("authorName", name);
            comment.put("text", text);
            comment.put("createdAt", FieldValue.serverTimestamp());
            firestoreDb.collection("multimedia").document(String.valueOf(mediaId)).collection("comments").add(comment);
        });
    }

    public LiveData<List<Comment>> getComments(int mediaId) {
        if (commentsRegistration != null && currentCommentsMediaId != mediaId) {
            commentsRegistration.remove();
            commentsRegistration = null;
        }

        if (commentsRegistration == null) {
            currentCommentsMediaId = mediaId;
            commentsRegistration = firestoreDb.collection("multimedia").document(String.valueOf(mediaId)).collection("comments")
                    .orderBy("createdAt", Query.Direction.ASCENDING)
                    .addSnapshotListener((value, errorLive) -> {
                        if(value != null) {
                            List<Comment> list = new ArrayList<>();
                            for(DocumentSnapshot doc : value) {
                                Comment c = new Comment();
                                c.authorName = doc.getString("authorName");
                                c.text = doc.getString("text");
                                c.createdAt = doc.getDate("createdAt");
                                list.add(c);
                            }
                            commentsLive.setValue(list);
                            commentCount.setValue(list.size());
                        }
                    });
        }
        return commentsLive;
    }

    public LiveData<Integer> getCommentCount() {
        return commentCount;
    }

    public void saveToTracking(TrackingEntity entity) {
        String uid = getCurrentUserId();
        if(uid.isEmpty()) return;

        Map<String, Object> data = new HashMap<>();
        data.put("tmdbId", entity.id);
        data.put("title", entity.title);
        data.put("type", entity.type);
        data.put("backdropPath", entity.backdropPath);
        data.put("dateWatched", entity.dateWatched);
        data.put("rating", entity.rating);
        data.put("imageUri", entity.imageUri);
        data.put("createdAt", FieldValue.serverTimestamp());

        try {
            java.util.Date d = new java.text.SimpleDateFormat("d/M/yyyy", java.util.Locale.getDefault()).parse(entity.dateWatched);
            if (d != null) data.put("dateWatchedMs", d.getTime());
        } catch (Exception e) {
            data.put("dateWatchedMs", 0L);
        }

        firestoreDb.collection("users").document(uid).collection("seguimiento").document(String.valueOf(entity.id)).set(data);
    }

    public LiveData<List<TrackingEntity>> getFilteredTrackingList(String titleQuery, String typeFilter, Float minRating, Long dateFromMs, Long dateToMs, String orderByField, boolean isDescending) {
        String uid = getCurrentUserId();
        if(uid.isEmpty()) return firestoreTrackingList;

        if (trackingRegistration != null) {
            trackingRegistration.remove();
        }

        Query query = firestoreDb.collection("users").document(uid).collection("seguimiento");

        if (typeFilter != null && !typeFilter.equals("all")) {
            query = query.whereEqualTo("type", typeFilter);
        }

        if (titleQuery != null && !titleQuery.trim().isEmpty()) {
            query = query.whereGreaterThanOrEqualTo("title", titleQuery)
                    .whereLessThanOrEqualTo("title", titleQuery + "\uf8ff")
                    .orderBy("title", Query.Direction.ASCENDING);

        } else if ((dateFromMs != null || dateToMs != null) || (minRating != null && minRating > 0)) {
            if (dateFromMs != null) query = query.whereGreaterThanOrEqualTo("dateWatchedMs", dateFromMs);
            if (dateToMs != null) query = query.whereLessThanOrEqualTo("dateWatchedMs", dateToMs);

            if (minRating != null && minRating > 0) {
                query = query.whereGreaterThanOrEqualTo("rating", minRating);
            }

            if (dateFromMs != null || dateToMs != null) {
                query = query.orderBy("dateWatchedMs", Query.Direction.DESCENDING);
            } else if (minRating != null && minRating > 0) {
                query = query.orderBy("rating", Query.Direction.DESCENDING);
            }

        } else if (orderByField != null && !orderByField.isEmpty()) {
            Query.Direction direction = isDescending ? Query.Direction.DESCENDING : Query.Direction.ASCENDING;
            query = query.orderBy(orderByField, direction);

        } else {
            query = query.orderBy("createdAt", Query.Direction.DESCENDING);
        }

        trackingRegistration = query.addSnapshotListener((value, errorLive) -> {
            if (errorLive != null) {

                android.util.Log.e("FIRESTORE_FILTROS", "\n\n🚨 FIREBASE PIDE CREAR 1 ÍNDICE SUELTO 🚨\n" +
                        "Abre el siguiente enlace azul:\n" + errorLive.getMessage() + "\n\n");
                return;
            }

            if (value != null) {
                List<TrackingEntity> list = new ArrayList<>();
                for (DocumentSnapshot doc : value.getDocuments()) {
                    TrackingEntity entity = new TrackingEntity();
                    Long tmdbId = doc.getLong("tmdbId");
                    if (tmdbId != null) entity.id = tmdbId.intValue();
                    entity.title = doc.getString("title");
                    String type = doc.getString("type");
                    entity.type = (type != null ? type : "movie");
                    entity.backdropPath = doc.getString("backdropPath");
                    entity.dateWatched = doc.getString("dateWatched");
                    Double rating = doc.getDouble("rating");
                    if (rating != null) entity.rating = rating.floatValue();
                    entity.imageUri = doc.getString("imageUri");
                    list.add(entity);
                }
                firestoreTrackingList.setValue(list);
            }
        });
        return firestoreTrackingList;
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        if (pendingRegistration != null) pendingRegistration.remove();
        if (trackingRegistration != null) trackingRegistration.remove();
        if (commentsRegistration != null) commentsRegistration.remove();
    }
}