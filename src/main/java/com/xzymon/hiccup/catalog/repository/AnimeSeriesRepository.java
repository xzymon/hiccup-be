package com.xzymon.hiccup.catalog.repository;

import com.xzymon.hiccup.catalog.domain.AnimeSeries;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnimeSeriesRepository extends JpaRepository<AnimeSeries, Integer> {
}
