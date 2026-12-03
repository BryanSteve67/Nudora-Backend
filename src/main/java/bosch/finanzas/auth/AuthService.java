package bosch.finanzas.auth;

import java.nio.charset.StandardCharsets;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import bosch.finanzas.categoria.CategoriaService;
import bosch.finanzas.error.ConflictoException;
import bosch.finanzas.error.CredencialesInvalidasException;
import bosch.finanzas.error.ValidacionException;
import bosch.finanzas.usuario.Usuario;
import bosch.finanzas.usuario.UsuarioRepository;

@Service
public class AuthService {

    private static final int MAX_BYTES_BCRYPT = 72;

    private final UsuarioRepository usuarioRepository;
    private final CategoriaService categoriaService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    // Hash de relleno: se compara cuando el email no existe, para que tarde lo mismo
    private final String hashRelleno;

    public AuthService(UsuarioRepository usuarioRepository, CategoriaService categoriaService,
                       PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.usuarioRepository = usuarioRepository;
        this.categoriaService = categoriaService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.hashRelleno = passwordEncoder.encode("relleno-sin-uso");
    }

    @Transactional
    public Usuario registrar(String email, String contrasena, String nombre) {
        if (contrasena.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES_BCRYPT) {
            throw new ValidacionException("contrasena", "La contraseña es demasiado larga");
        }
        Usuario usuario = new Usuario(email, passwordEncoder.encode(contrasena), nombre.trim());
        try {
            usuarioRepository.saveAndFlush(usuario);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictoException("Ya existe un usuario registrado con ese email");
        }
        categoriaService.crearIniciales(usuario);
        return usuario;
    }

    @Transactional(readOnly = true)
    public JwtService.TokenEmitido iniciarSesion(String email, String contrasena) {
        Usuario usuario = usuarioRepository.buscarPorEmail(email.trim()).orElse(null);
        boolean demasiadoLarga = contrasena.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES_BCRYPT;

        String hash = (usuario != null) ? usuario.getPasswordHash() : hashRelleno;
        boolean coincide = !demasiadoLarga && passwordEncoder.matches(contrasena, hash);

        if (usuario == null || !coincide) {
            throw new CredencialesInvalidasException();
        }
        return jwtService.generar(usuario);
    }
}