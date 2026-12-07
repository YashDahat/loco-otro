package com.webappfoundation.site.suggestion;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SuggestionRepository extends JpaRepository<Suggestion, Long> {

    List<Suggestion> findByUserIdOrderByCreatedAtDesc(Integer userId);

    List<Suggestion> findByStatusOrderByUpdatedAtDesc(SuggestionStatus status);

    List<Suggestion> findAllByOrderByCreatedAtDesc();

    boolean existsByUserId(Integer userId);

    boolean existsByText(String text);
}
