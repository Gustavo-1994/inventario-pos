package co.portafolio.inventario.web;

import co.portafolio.inventario.security.UsuarioAutenticado;
import co.portafolio.inventario.service.UsuarioService;
import co.portafolio.inventario.web.dto.AuthDtos.ActualizarUsuarioRequest;
import co.portafolio.inventario.web.dto.AuthDtos.LoginRequest;
import co.portafolio.inventario.web.dto.AuthDtos.TokenResponse;
import co.portafolio.inventario.web.dto.AuthDtos.UsuarioRequest;
import co.portafolio.inventario.web.dto.AuthDtos.UsuarioResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Usuarios")
public class AuthController {

    private final UsuarioService usuarios;

    public AuthController(UsuarioService usuarios) {
        this.usuarios = usuarios;
    }

    @PostMapping("/api/auth/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest r) {
        return usuarios.login(r);
    }

    @GetMapping("/api/usuarios/yo")
    public UsuarioResponse yo(@AuthenticationPrincipal UsuarioAutenticado u) {
        return UsuarioResponse.de(usuarios.obtener(u.id()));
    }

    @GetMapping("/api/usuarios")
    @PreAuthorize("hasRole('ADMIN')")
    public List<UsuarioResponse> listar() {
        return usuarios.listar().stream().map(UsuarioResponse::de).toList();
    }

    @PostMapping("/api/usuarios")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public UsuarioResponse crear(@Valid @RequestBody UsuarioRequest r) {
        return UsuarioResponse.de(usuarios.crear(r));
    }

    @PatchMapping("/api/usuarios/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public UsuarioResponse actualizar(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable Long id,
            @Valid @RequestBody ActualizarUsuarioRequest r) {
        return UsuarioResponse.de(usuarios.actualizar(u, id, r));
    }
}
