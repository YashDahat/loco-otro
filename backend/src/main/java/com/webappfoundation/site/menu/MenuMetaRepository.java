package com.webappfoundation.site.menu;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MenuMetaRepository extends JpaRepository<MenuMeta, Long> {

    Optional<MenuMeta> findByProductId(Long productId);

    List<MenuMeta> findByProductIdIn(Collection<Long> productIds);
}
