package co.portafolio.inventario.config;

import co.portafolio.inventario.repository.ProductoRepository;
import co.portafolio.inventario.service.UsuarioService;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

@Component
public class Inicializador implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(Inicializador.class);

    private final AppProperties props;
    private final UsuarioService usuarios;
    private final ProductoRepository productos;
    private final DataSource dataSource;

    public Inicializador(AppProperties props, UsuarioService usuarios, ProductoRepository productos,
            DataSource dataSource) {
        this.props = props;
        this.usuarios = usuarios;
        this.productos = productos;
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        AppProperties.Admin admin = props.admin();
        if (admin != null) {
            usuarios.asegurarAdministrador(admin.nombre(), admin.email(), admin.password());
        }
        if (props.demo() && productos.count() == 0) {
            new ResourceDatabasePopulator(new ClassPathResource("db/ejemplo/datos_ejemplo.sql")).execute(dataSource);
            log.info("Datos de ejemplo cargados. Cajero: cajero@tienda.co / Cajero123");
        }
    }
}
