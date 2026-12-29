package co.concesionario.garantias;

import java.time.Clock;
import java.time.ZoneId;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@OpenAPIDefinition(info = @Info(title = "Garantías de repuestos", version = "1"))
public class GarantiasApplication {

	public static void main(String[] args) {
		SpringApplication.run(GarantiasApplication.class, args);
	}

	/** "Hoy" es el día en Colombia, aunque el servidor corra en UTC. */
	@Bean
	Clock reloj(@Value("${garantias.zona-horaria}") ZoneId zona) {
		return Clock.system(zona);
	}

}
