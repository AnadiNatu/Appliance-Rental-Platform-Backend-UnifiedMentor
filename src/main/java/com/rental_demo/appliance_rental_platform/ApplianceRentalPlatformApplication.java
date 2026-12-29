package com.rental_demo.appliance_rental_platform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@EnableCaching
@EnableAsync
@EnableScheduling
public class ApplianceRentalPlatformApplication {

	public static void main(String[] args) {
		SpringApplication.run(ApplianceRentalPlatformApplication.class, args);
	}

}
