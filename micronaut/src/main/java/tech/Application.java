package tech;

import org.jspecify.annotations.NonNull;

import io.micronaut.runtime.Micronaut;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.servers.Server;

@OpenAPIDefinition(
    info = @Info(title = "Showcase Product Catalogue API", version = "1.2.0",
        description = "The common, unauthenticated, read-only catalogue API. Search and category filtering are performed by clients."),
    servers = @Server(url = "/"))
public class Application {

    public static void main(@NonNull String [] args) {
        Micronaut.run(Application.class, args);
    }
}