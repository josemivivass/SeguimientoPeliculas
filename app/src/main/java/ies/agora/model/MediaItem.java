package ies.agora.model;

import java.io.Serializable;

public class MediaItem implements Serializable {
    private int id;
    private String title;
    private String name;
    private String poster_path;
    private String backdrop_path;
    private String overview;
    private String type;
    private String release_date;
    private String first_air_date;

    public int getId() { return id; }
    public String getDisplayTitle() { return title != null ? title : name; }

    public String getPosterPath() { return "https://image.tmdb.org/t/p/w500" + poster_path; }

    public String getBackdropPath() {
        if (backdrop_path != null && !backdrop_path.startsWith("http")) {
            return "https://image.tmdb.org/t/p/w780" + backdrop_path;
        }
        return backdrop_path != null ? backdrop_path : getPosterPath();
    }

    public String getOverview() { return overview; }
    public String getType() { return type; }
    public String getYear() {
        String date = release_date != null ? release_date : first_air_date;
        if (date != null && date.length() >= 4) {
            return date.substring(0, 4);
        }
        return "";
    }

    public void setId(int id) { this.id = id; }
    public void setTitle(String title) { this.title = title; }
    public void setType(String type) { this.type = type; }
    public void setBackdropPath(String backdrop_path) { this.backdrop_path = backdrop_path; }
    public void setOverview(String overview) { this.overview = overview; }
    public void setReleaseDate(String release_date) { this.release_date = release_date; }
}