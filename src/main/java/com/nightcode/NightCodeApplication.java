package com.nightcode;

import com.nightcode.cli.ChatShell;
import com.nightcode.config.NightCodeProperties;
import com.nightcode.llm.LLMClient;
import com.nightcode.llm.model.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Bean;

import java.util.List;

@SpringBootApplication
@ConfigurationPropertiesScan
public class NightCodeApplication {

	public static void main(String[] args) {
		SpringApplication.run(NightCodeApplication.class, args);
	}

	@Bean
	CommandLineRunner runner(ChatShell chatShell,NightCodeProperties properties) {

		if(properties.apiKey().isBlank()){
			throw  new RuntimeException("API KEY IS NULL");
		}
		return args -> chatShell.start();
	}
}
