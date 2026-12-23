package com.xzymon.hiccup.catalog.repository;

import com.xzymon.hiccup.catalog.domain.KanaSimilarity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KanaSimilarityRepository extends JpaRepository<KanaSimilarity, KanaSimilarity.Key> {
}
