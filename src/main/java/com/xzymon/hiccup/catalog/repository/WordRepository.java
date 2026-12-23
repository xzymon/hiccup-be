package com.xzymon.hiccup.catalog.repository;

import com.xzymon.hiccup.catalog.domain.Word;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WordRepository extends JpaRepository<Word, Integer> {
}
