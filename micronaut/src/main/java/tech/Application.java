package tech;

import org.jspecify.annotations.NonNull;

import io.micronaut.runtime.Micronaut;

public class Application {

    public static void main(@NonNull String [] args) {
        Micronaut.run(Application.class, args);
    }
}