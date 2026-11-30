package cl.duoc.perfulandia.contacto;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@OpenAPIDefinition(info = @Info(title = "Perfulandia - API de Contacto", version = "1.0",
        description = "Envío público de mensajes de contacto; consulta, cambio de estado y eliminación solo para ADMINISTRADOR (JWT)."))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class ContactoServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(ContactoServiceApplication.class, args);
	}

}
