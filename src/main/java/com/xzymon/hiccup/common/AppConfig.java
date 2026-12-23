package com.xzymon.hiccup.common;

import java.time.Clock;
import java.util.Random;
import java.util.random.RandomGenerator;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableCaching
class AppConfig {

	@Bean
	Clock clock() {
		return Clock.systemDefaultZone();
	}

	/** {@link Random} jest bezpieczny wątkowo; w testach można podstawić generator z ziarnem. */
	@Bean
	RandomGenerator randomGenerator() {
		return new Random();
	}

}
