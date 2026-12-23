package com.xzymon.hiccup;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class HiccupApplication {

	public static void main(String[] args) {
		SpringApplication.run(HiccupApplication.class, args);
	}

}
