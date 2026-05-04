package ies.agora.model;

import java.util.List;

public class MediaDetail {
    private String title;
    private String name;
    private String overview;
    private List<Genre> genres;
    private Integer number_of_seasons;
    private List<Network> networks;
    private List<ProductionCompany> production_companies;

    public String getTitle() {
        return title;
    }

    public String getName() {
        return name;
    }

    public String getOverview() {
        return overview;
    }

    public List<Genre> getGenres() {
        return genres;
    }

    public Integer getNumberOfSeasons() {
        return number_of_seasons;
    }

    public List<Network> getNetworks() {
        return networks;
    }

    public List<ProductionCompany> getProductionCompanies() {
        return production_companies;
    }
}