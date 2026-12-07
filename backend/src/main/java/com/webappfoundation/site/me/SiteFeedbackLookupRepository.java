package com.webappfoundation.site.me;

import com.webappfoundation.model.OrderFeedback;
import org.springframework.data.jpa.repository.JpaRepository;

/** Read-only lookup over the foundation's order feedback (separate repo so the fenced one is untouched). */
public interface SiteFeedbackLookupRepository extends JpaRepository<OrderFeedback, Long> {

    boolean existsByUserId(Integer userId);
}
