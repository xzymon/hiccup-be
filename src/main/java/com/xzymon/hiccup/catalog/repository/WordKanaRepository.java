package com.xzymon.hiccup.catalog.repository;

import com.xzymon.hiccup.catalog.domain.WordKana;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WordKanaRepository extends JpaRepository<WordKana, WordKana.Key> {
}
