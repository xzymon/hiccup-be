package com.xzymon.hiccup.catalog.repository;

import com.xzymon.hiccup.catalog.domain.Kana;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KanaRepository extends JpaRepository<Kana, Integer> {
}
