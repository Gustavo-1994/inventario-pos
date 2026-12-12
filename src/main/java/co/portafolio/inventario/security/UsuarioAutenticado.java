package co.portafolio.inventario.security;

import co.portafolio.inventario.domain.Rol;

public record UsuarioAutenticado(Long id, String email, Rol rol) {

    public boolean esAdmin() {
        return rol == Rol.ADMIN;
    }
}
