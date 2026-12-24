package com.xzymon.hiccup.catalog.repository;

import java.util.List;

import com.xzymon.hiccup.catalog.domain.AnimeCharacter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AnimeCharacterRepository extends JpaRepository<AnimeCharacter, Integer> {

	@Query("select c from AnimeCharacter c join fetch c.series order by c.id")
	List<AnimeCharacter> findAllWithSeries();

}
