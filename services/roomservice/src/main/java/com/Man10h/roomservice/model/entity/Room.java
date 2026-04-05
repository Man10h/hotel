package com.Man10h.roomservice.model.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.BatchSize;
import org.springframework.data.annotation.CreatedDate;
import java.time.LocalDateTime;
import java.util.List;


@Entity
@Table(name = "rooms")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String roomNumber;
    private Double pricePerNight;
    private Integer floor;
    private String description;

    @Enumerated(EnumType.STRING)
    private RoomType roomType;

    @Enumerated(EnumType.STRING)
    private RoomStatus roomStatus = RoomStatus.AVAILABLE;

    @CreatedDate
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    public void onUpdate() { this.updatedAt = LocalDateTime.now(); }

    @OneToMany(mappedBy = "room", cascade = CascadeType.ALL)
    @BatchSize(size = 10)
    private List<Image> images;

    public boolean isAvailable() {
        return this.roomStatus == RoomStatus.AVAILABLE;
    }

    public void reserve() {
        if (!isAvailable()) {
            throw new IllegalStateException("Room " + roomNumber + " is not available");
        }
        this.roomStatus = RoomStatus.RESERVED;
    }

    public void release() {
        this.roomStatus = RoomStatus.AVAILABLE;
    }
}

