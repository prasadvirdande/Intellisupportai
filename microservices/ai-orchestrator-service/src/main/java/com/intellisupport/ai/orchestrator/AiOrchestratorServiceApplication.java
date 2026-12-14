package com.intellisupport.ai.orchestrator;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class AiOrchestratorServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(AiOrchestratorServiceApplication.class, args);
	}

}
