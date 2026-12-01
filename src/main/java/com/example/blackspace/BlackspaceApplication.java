package com.example.blackspace;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class BlackspaceApplication {

	public static void main(String[] args) {
		SpringApplication.run(BlackspaceApplication.class, args);
	}

}
