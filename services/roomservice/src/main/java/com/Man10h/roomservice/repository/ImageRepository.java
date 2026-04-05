package com.Man10h.roomservice.repository;

import com.Man10h.roomservice.model.entity.Image;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ImageRepository extends JpaRepository<Image, Long> {
}
