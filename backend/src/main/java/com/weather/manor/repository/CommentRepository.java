package com.weather.manor.repository;

import com.weather.manor.domain.Comment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {
    List<Comment> findByCityCodeOrderByCreatedAtAsc(String cityCode);

    List<Comment> findByUserIdOrderByCreatedAtDesc(Long userId);

    void deleteByCityCode(String cityCode);
}
