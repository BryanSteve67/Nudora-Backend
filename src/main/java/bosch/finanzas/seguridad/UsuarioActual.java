package bosch.finanzas.seguridad;

import org.springframework.security.core.Authentication;

public final class UsuarioActual {

    private UsuarioActual() {
    }

    /** El nombre de la autenticación de un JWT es su 'sub': el id del usuario. */
    public static Long id(Authentication autenticacion) {
        return Long.valueOf(autenticacion.getName());
    }
}