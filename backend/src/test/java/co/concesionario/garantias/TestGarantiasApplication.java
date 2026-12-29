package co.concesionario.garantias;

import org.springframework.boot.SpringApplication;

public class TestGarantiasApplication {

	public static void main(String[] args) {
		SpringApplication.from(GarantiasApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
