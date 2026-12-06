package com.coxitas.projetoapijava;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class ProjetoapijavaApplication {

	public static void main(String[] args) {
		SpringApplication.run(ProjetoapijavaApplication.class, args);
	}

}
