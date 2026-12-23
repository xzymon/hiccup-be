package com.xzymon.hiccup.user;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface AppUserRepository extends JpaRepository<AppUser, Integer> {

	Optional<AppUser> findByUsername(String username);

	@Modifying
	@Query(value = "INSERT INTO app_user (username) VALUES (:username) ON CONFLICT DO NOTHING", nativeQuery = true)
	void insertIfAbsent(String username);

}
