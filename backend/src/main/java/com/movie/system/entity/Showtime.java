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
import com.movie.system.dto.response.ShowtimeDTO;

@Data
@Entity
@Table(name = "showtime")
public class Showtime {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long movieId;

    @Column(nullable = false)
    private Long hallId;

    @Column(nullable = false, length = 20)
    private String showDate;

    @Column(nullable = false, length = 10)
    private String showTime;

    @Column(nullable = false)
    private Double price;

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

    public ShowtimeDTO toDTO() {
        ShowtimeDTO dto = new ShowtimeDTO();
        dto.setId(this.id);
        dto.setMovieId(this.movieId);
        dto.setHallId(this.hallId);
        dto.setShowDate(this.showDate);
        dto.setShowTime(this.showTime);
        dto.setPrice(this.price);
        dto.setStatus(this.status);
        dto.setCreateTime(this.createTime);
        return dto;
    }
}
