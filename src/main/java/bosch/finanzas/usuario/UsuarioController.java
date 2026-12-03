package bosch.finanzas.usuario;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import bosch.finanzas.seguridad.UsuarioActual;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/me")
    public UsuarioResponse yo(Authentication autenticacion) {
        return UsuarioResponse.desde(usuarioService.obtenerPorId(UsuarioActual.id(autenticacion)));
    }
}