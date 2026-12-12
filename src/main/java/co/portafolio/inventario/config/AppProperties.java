package co.portafolio.inventario.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(String zonaHoraria, Jwt jwt, Alertas alertas, Admin admin, boolean demo) {

    public record Jwt(String secreto, long expiracionMinutos) {
    }

    public record Alertas(int diasVencimiento) {
    }

    public record Admin(String nombre, String email, String password) {
    }
}
