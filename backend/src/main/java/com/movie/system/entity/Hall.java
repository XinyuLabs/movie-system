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
import com.movie.system.dto.response.HallDTO;

@Data
@Entity
@Table(name = "hall")
public class Hall {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String name; // 影厅名称

    @Column(nullable = false)
    private Integer rows;

    @Column(nullable = false)
    private Integer cols;

    @Column(columnDefinition = "TEXT")
    private String seatMap;

    @Column(nullable = false, length = 20)
    private String status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    @PrePersist
    public void prePersist() {
        if (this.status == null) {
            this.status = "ENABLED";
        }
        this.createTime = LocalDateTime.now();
        this.updateTime = LocalDateTime.now();
    }

    @PreUpdate
    public void preUpdate() {
        this.updateTime = LocalDateTime.now();
    }

    public HallDTO toDTO() {
        HallDTO dto = new HallDTO();
        dto.setId(this.id);
        dto.setName(this.name);
        dto.setRows(this.rows);
        dto.setCols(this.cols);
        dto.setSeatMap(this.seatMap);
        dto.setStatus(this.status);
        dto.setCreateTime(this.createTime);
        return dto;
    }
}
