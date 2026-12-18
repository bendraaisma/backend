package tech.draaisma;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@SpringBootApplication
@OpenAPIDefinition(
		info = @Info(title = "Showcase Product Catalogue API", version = "1.2.0",
				description = "The common, unauthenticated, read-only catalogue API. Search and category filtering are performed by clients. Spring Boot also provides an AI assistant."),
		servers = @Server(url = "/"))
public class ShowcaseApplication {
	@Bean
	WebMvcConfigurer documentationRedirect() {
		return new WebMvcConfigurer() {
			@Override
			public void addViewControllers(ViewControllerRegistry registry) {
				registry.addRedirectViewController("/", "/swagger-ui/index.html");
			}
		};
	}

	public static void main(String[] args) {
		SpringApplication.run(ShowcaseApplication.class, args);
	}
}
