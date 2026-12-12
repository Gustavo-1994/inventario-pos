package co.portafolio.inventario.integracion;

import java.time.LocalDateTime;
import java.time.ZoneId;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.utility.DockerImageName;

@TestConfiguration(proxyBeanMethods = false)
public class InfraestructuraPruebas {

    public static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 19, 10, 0);

    @Bean
    @ServiceConnection
    MySQLContainer<?> mysql() {
        return new MySQLContainer<>(DockerImageName.parse("mysql:8.4"));
    }

    @Bean
    @Primary
    RelojMutable relojMutable() {
        return new RelojMutable(AHORA, ZoneId.of("America/Bogota"));
    }
}
