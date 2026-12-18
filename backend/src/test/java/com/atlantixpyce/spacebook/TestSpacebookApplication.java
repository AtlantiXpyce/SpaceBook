package com.atlantixpyce.spacebook;

import org.springframework.boot.SpringApplication;

public class TestSpacebookApplication {

	public static void main(String[] args) {
		SpringApplication.from(SpacebookApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
