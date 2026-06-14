package com.movie.system.entity;

import lombok.Data;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Column;
import java.time.LocalDateTime;
import com.movie.system.dto.response.MovieDTO;

@Data // 自动生成getter和setter方法
@Entity
@Table(name = "movie")
public class Movie {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String title;

    @Column(nullable = false, length = 10)
    private String year;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String directors;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String actors;

    @Column(nullable = false, length = 50)
    private String genres;

    @Column(length = 50)
    private String region;

    @Column(length = 20)
    private String language;

    @Column(nullable = false, length = 10)
    private String releaseDate;

    @Column(nullable = false, length = 50)
    private String runtime;

    @Column(length = 50)
    private String aka;

    @Column
    private double rating;

    @Column
    private Integer votes;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String summary;

    @Column(nullable = false, length = 100)
    private String posterUrl;

    @Column(nullable = false, length = 20)
    private String status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    @PrePersist
    public void prePersist() {
        if (this.status == null) {
            this.status = "SHOWING";
        }
        this.createTime = LocalDateTime.now();
        this.updateTime = LocalDateTime.now();
    }

    @PreUpdate
    public void preUpdate() {
        this.updateTime = LocalDateTime.now();
    }

    public MovieDTO toDTO() {
        MovieDTO dto = new MovieDTO();
        dto.setId(this.id);
        dto.setTitle(this.title);
        dto.setYear(this.year);
        dto.setDirectors(this.directors);
        dto.setActors(this.actors);
        dto.setGenres(this.genres);
        dto.setRegion(this.region);
        dto.setLanguage(this.language);
        dto.setReleaseDate(this.releaseDate);
        dto.setRuntime(this.runtime);
        dto.setAka(this.aka);
        dto.setRating(this.rating);
        dto.setVotes(this.votes);
        dto.setSummary(this.summary);
        dto.setPosterUrl(this.posterUrl);
        dto.setStatus(this.status);
        return dto;
    }
}
