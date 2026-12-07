package com.webappfoundation.site.facts;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SiteFactRepository extends JpaRepository<SiteFact, Long> {

    Optional<SiteFact> findByFactKey(String factKey);

    boolean existsByFactKey(String factKey);

    List<SiteFact> findAllByOrderBySortOrderAscFactKeyAsc();
}
