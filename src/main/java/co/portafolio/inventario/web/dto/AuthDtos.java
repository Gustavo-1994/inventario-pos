package co.portafolio.inventario.web.dto;

import co.portafolio.inventario.domain.Rol;
import co.portafolio.inventario.domain.Usuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {
    }

    public record TokenResponse(String token, Long usuarioId, String nombre, Rol rol) {
    }

    public record UsuarioRequest(
            @NotBlank @Size(max = 100) String nombre,
            @NotBlank @Email @Size(max = 120) String email,
            @NotBlank @Size(min = 8, max = 72) String password,
            @NotNull Rol rol) {
    }

    public record ActualizarUsuarioRequest(
            @Size(max = 100) String nombre, Rol rol, Boolean activo, @Size(min = 8, max = 72) String password) {
    }

    public record UsuarioResponse(Long id, String nombre, String email, Rol rol, boolean activo) {

        public static UsuarioResponse de(Usuario u) {
            return new UsuarioResponse(u.getId(), u.getNombre(), u.getEmail(), u.getRol(), u.isActivo());
        }
    }
}
