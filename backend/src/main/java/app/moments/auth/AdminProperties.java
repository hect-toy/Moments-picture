package app.moments.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Cuenta inicial del organizador, creada al arrancar si todavía no hay ninguna. */
@ConfigurationProperties(prefix = "moments.admin")
public record AdminProperties(String email, String password, String name) {}
