package com.example.passwordreset;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class PasswordresetApplication {

	public static void main(String[] args) {
		SpringApplication.run(PasswordresetApplication.class, args);
	}

}
