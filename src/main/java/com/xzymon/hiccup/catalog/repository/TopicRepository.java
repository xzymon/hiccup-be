package com.xzymon.hiccup.catalog.repository;

import com.xzymon.hiccup.catalog.domain.Topic;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TopicRepository extends JpaRepository<Topic, Integer> {
}
