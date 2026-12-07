package com.webappfoundation.site.me;

import com.webappfoundation.model.ProductReview;
import org.springframework.data.jpa.repository.JpaRepository;

/** Read-only lookup over the foundation's product reviews (separate repo so the fenced one is untouched). */
public interface SiteReviewLookupRepository extends JpaRepository<ProductReview, Long> {

    boolean existsByUserId(Integer userId);
}
