package bosch.finanzas.usuario;

import java.time.Instant;

public record UsuarioResponse(Long id, String email, String nombre, Instant creadoEn) {

    public static UsuarioResponse desde(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(), usuario.getEmail(), usuario.getNombre(), usuario.getCreadoEn());
    }
}