package co.portafolio.inventario.service;

import co.portafolio.inventario.domain.Rol;
import co.portafolio.inventario.domain.Usuario;
import co.portafolio.inventario.exception.ConflictoException;
import co.portafolio.inventario.exception.NoEncontradoException;
import co.portafolio.inventario.exception.ReglaNegocioException;
import co.portafolio.inventario.repository.UsuarioRepository;
import co.portafolio.inventario.security.JwtService;
import co.portafolio.inventario.security.UsuarioAutenticado;
import co.portafolio.inventario.web.dto.AuthDtos.ActualizarUsuarioRequest;
import co.portafolio.inventario.web.dto.AuthDtos.LoginRequest;
import co.portafolio.inventario.web.dto.AuthDtos.TokenResponse;
import co.portafolio.inventario.web.dto.AuthDtos.UsuarioRequest;
import java.util.List;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public UsuarioService(UsuarioRepository usuarios, PasswordEncoder encoder, JwtService jwt) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest r) {
        Usuario u = usuarios.findByEmailIgnoreCase(r.email())
                .filter(x -> encoder.matches(r.password(), x.getPasswordHash()))
                .filter(Usuario::isActivo)
                .orElseThrow(() -> new BadCredentialsException("credenciales"));
        String token = jwt.generar(new UsuarioAutenticado(u.getId(), u.getEmail(), u.getRol()));
        return new TokenResponse(token, u.getId(), u.getNombre(), u.getRol());
    }

    @Transactional(readOnly = true)
    public Usuario obtener(Long id) {
        return usuarios.findById(id).orElseThrow(() -> new NoEncontradoException("Usuario no encontrado"));
    }

    @Transactional(readOnly = true)
    public List<Usuario> listar() {
        return usuarios.findAllByOrderByNombre();
    }

    @Transactional
    public Usuario crear(UsuarioRequest r) {
        return crear(r.nombre(), r.email(), r.password(), r.rol());
    }

    @Transactional
    public Usuario crear(String nombre, String email, String password, Rol rol) {
        if (usuarios.existsByEmailIgnoreCase(email)) {
            throw new ConflictoException("EMAIL_EN_USO", "El correo ya está registrado");
        }
        Usuario u = new Usuario();
        u.setNombre(nombre.trim());
        u.setEmail(email.toLowerCase());
        u.setPasswordHash(encoder.encode(password));
        u.setRol(rol);
        return usuarios.save(u);
    }

    @Transactional
    public Usuario actualizar(UsuarioAutenticado actor, Long id, ActualizarUsuarioRequest r) {
        Usuario u = obtener(id);
        boolean esElMismo = u.getId().equals(actor.id());
        if (esElMismo && (Boolean.FALSE.equals(r.activo()) || (r.rol() != null && r.rol() != Rol.ADMIN))) {
            throw new ReglaNegocioException("AUTOBLOQUEO", "No puede desactivarse ni quitarse el rol de administrador");
        }
        if (r.nombre() != null && !r.nombre().isBlank()) {
            u.setNombre(r.nombre().trim());
        }
        if (r.rol() != null) {
            u.setRol(r.rol());
        }
        if (r.activo() != null) {
            u.setActivo(r.activo());
        }
        if (r.password() != null && !r.password().isBlank()) {
            u.setPasswordHash(encoder.encode(r.password()));
        }
        return u;
    }

    @Transactional
    public void asegurarAdministrador(String nombre, String email, String password) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            return;
        }
        if (!usuarios.existsByEmailIgnoreCase(email)) {
            crear(nombre == null || nombre.isBlank() ? "Administrador" : nombre, email, password, Rol.ADMIN);
        }
    }
}
