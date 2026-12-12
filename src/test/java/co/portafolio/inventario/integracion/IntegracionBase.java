package co.portafolio.inventario.integracion;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
@Import(InfraestructuraPruebas.class)
abstract class IntegracionBase {

    static final String ADMIN_EMAIL = "admin@test.co";
    static final String ADMIN_PASSWORD = "Admin12345";
    private static final AtomicInteger SECUENCIA = new AtomicInteger();

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired RelojMutable reloj;

    @BeforeEach
    void reiniciarReloj() {
        reloj.fijar(InfraestructuraPruebas.AHORA);
    }

    ResultActions enviar(MockHttpServletRequestBuilder req, String token, Object cuerpo) throws Exception {
        if (token != null) {
            req.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        if (cuerpo != null) {
            req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(cuerpo));
        }
        return mvc.perform(req);
    }

    JsonNode leer(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString());
    }

    String login(String email, String password) throws Exception {
        return leer(enviar(post("/api/auth/login"), null, Map.of("email", email, "password", password))
                .andExpect(status().isOk())).get("token").asText();
    }

    String tokenAdmin() throws Exception {
        return login(ADMIN_EMAIL, ADMIN_PASSWORD);
    }

    int siguiente() {
        return SECUENCIA.incrementAndGet();
    }

    int secuenciaActual() {
        return SECUENCIA.get();
    }

    String cajeroConCajaAbierta() throws Exception {
        int n = siguiente();
        String email = "cajero" + n + "@test.co";
        enviar(post("/api/usuarios"), tokenAdmin(), Map.of("nombre", "Cajero " + n, "email", email,
                "password", "Cajero123", "rol", "CAJERO")).andExpect(status().isCreated());
        String token = login(email, "Cajero123");
        enviar(post("/api/cajas/abrir"), token, Map.of("montoInicial", 50000)).andExpect(status().isCreated());
        return token;
    }

    long productoConStock(String nombre, String costo, String precio, int stock, int minimo) throws Exception {
        int n = siguiente();
        String admin = tokenAdmin();
        long categoriaId = leer(enviar(post("/api/categorias"), admin, Map.of("nombre", "Categoría " + n))
                .andExpect(status().isCreated())).get("id").asLong();
        long proveedorId = leer(enviar(post("/api/proveedores"), admin, Map.of("nombre", "Proveedor " + n))
                .andExpect(status().isCreated())).get("id").asLong();
        long productoId = leer(enviar(post("/api/productos"), admin, Map.of(
                "codigoBarras", "77000" + n, "nombre", nombre, "categoriaId", categoriaId,
                "precioCompra", costo, "precioVenta", precio, "stockMinimo", minimo))
                .andExpect(status().isCreated())).get("id").asLong();
        if (stock > 0) {
            enviar(post("/api/entradas"), admin, Map.of("proveedorId", proveedorId, "items",
                    new Object[] {Map.of("productoId", productoId, "cantidad", stock, "costoUnitario", costo)}))
                    .andExpect(status().isCreated());
        }
        return productoId;
    }

    int stockEnBd(long productoId) {
        return jdbc.queryForObject("SELECT stock FROM producto WHERE id = ?", Integer.class, productoId);
    }
}
