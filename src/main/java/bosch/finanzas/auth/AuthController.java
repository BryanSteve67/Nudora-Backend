package bosch.finanzas.auth;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import bosch.finanzas.usuario.Usuario;
import bosch.finanzas.usuario.UsuarioResponse;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/registro")
    public ResponseEntity<UsuarioResponse> registrar(@Valid @RequestBody RegistroRequest peticion) {
        Usuario nuevo = authService.registrar(peticion.email(), peticion.contrasena(), peticion.nombre());
        return ResponseEntity.status(HttpStatus.CREATED).body(UsuarioResponse.desde(nuevo));
    }

    @PostMapping("/login")
    public LoginResponse iniciarSesion(@Valid @RequestBody LoginRequest peticion) {
        JwtService.TokenEmitido token = authService.iniciarSesion(peticion.email(), peticion.contrasena());
        return new LoginResponse(token.valor(), "Bearer", token.caducaEn());
    }
}