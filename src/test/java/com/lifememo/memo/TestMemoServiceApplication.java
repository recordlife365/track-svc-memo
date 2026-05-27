package com.lifememo.memo;

import org.springframework.boot.SpringApplication;

public class TestMemoServiceApplication {

	public static void main(String[] args) {
		SpringApplication.from(MemoServiceApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
