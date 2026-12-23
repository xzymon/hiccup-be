package com.xzymon.hiccup.user;

import com.xzymon.hiccup.common.HiccupProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Etap 1: jeden użytkownik z konfiguracji, zakładany przy pierwszym użyciu. */
@Component
@RequiredArgsConstructor
class ConfiguredUserProvider implements CurrentUserProvider {

	private final AppUserRepository users;
	private final HiccupProperties properties;

	// osobna transakcja: wywołujący może działać w trybie tylko do odczytu
	@Override
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public int currentUserId() {
		String username = properties.user().defaultUsername();
		return users.findByUsername(username)
				.orElseGet(() -> {
					users.insertIfAbsent(username);
					return users.findByUsername(username).orElseThrow();
				})
				.getId();
	}

}
