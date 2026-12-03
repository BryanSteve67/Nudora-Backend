package bosch.finanzas.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import bosch.finanzas.categoria.CategoriaService;
import bosch.finanzas.error.ConflictoException;
import bosch.finanzas.error.CredencialesInvalidasException;
import bosch.finanzas.error.ValidacionException;
import bosch.finanzas.usuario.Usuario;
import bosch.finanzas.usuario.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    UsuarioRepository usuarioRepository;
    @Mock
    CategoriaService categoriaService;
    @Mock
    JwtService jwtService;

    // El cifrador es el real: así se prueba que de verdad se guarda un hash BCrypt
    PasswordEncoder encoder = new BCryptPasswordEncoder();
    AuthService servicio;

    @BeforeEach
    void preparar() {
        servicio = new AuthService(usuarioRepository, categoriaService, encoder, jwtService);
    }

    @Test
    void alRegistrarseSeGuardaUnHashEnMinusculasYSeCreanLasCategorias() {
        servicio.registrar("Ana.Perez@Example.com", "clave12345", "  Ana  ");

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).saveAndFlush(captor.capture());
        Usuario guardado = captor.getValue();

        assertThat(guardado.getEmail()).isEqualTo("ana.perez@example.com");
        assertThat(guardado.getNombre()).isEqualTo("Ana");
        assertThat(guardado.getPasswordHash()).isNotEqualTo("clave12345");
        assertThat(encoder.matches("clave12345", guardado.getPasswordHash())).isTrue();
        verify(categoriaService).crearIniciales(guardado);
    }

    @Test
    void unEmailDuplicadoSeConvierteEnConflictoYNoCreaCategorias() {
        when(usuarioRepository.saveAndFlush(any(Usuario.class)))
                .thenThrow(new DataIntegrityViolationException("duplicado"));

        assertThrows(ConflictoException.class,
                () -> servicio.registrar("ana@example.com", "clave12345", "Ana"));

        verifyNoInteractions(categoriaService);
    }

    @Test
    void unaContrasenaDeMasDe72BytesSeRechazaAunqueTengaMenosDe72Caracteres() {
        String cuarentaEnes = "\u00f1".repeat(40); // 40 caracteres, 80 bytes

        assertThrows(ValidacionException.class,
                () -> servicio.registrar("ana@example.com", cuarentaEnes, "Ana"));

        verifyNoInteractions(usuarioRepository);
    }

    @Test
    void conCredencialesCorrectasSeEmiteElToken() {
        Usuario ana = new Usuario("ana@example.com", encoder.encode("clave12345"), "Ana");
        when(usuarioRepository.buscarPorEmail("ana@example.com")).thenReturn(Optional.of(ana));
        JwtService.TokenEmitido esperado = new JwtService.TokenEmitido("token-falso", Instant.now());
        when(jwtService.generar(ana)).thenReturn(esperado);

        assertThat(servicio.iniciarSesion(" ana@example.com ", "clave12345")).isSameAs(esperado);
    }

    @Test
    void conContrasenaIncorrectaNoSeEmiteToken() {
        Usuario ana = new Usuario("ana@example.com", encoder.encode("clave12345"), "Ana");
        when(usuarioRepository.buscarPorEmail("ana@example.com")).thenReturn(Optional.of(ana));

        assertThrows(CredencialesInvalidasException.class,
                () -> servicio.iniciarSesion("ana@example.com", "otra-clave"));

        verifyNoInteractions(jwtService);
    }

    @Test
    void elErrorEsIgualParaEmailInexistenteYContrasenaIncorrecta() {
        Usuario ana = new Usuario("ana@example.com", encoder.encode("clave12345"), "Ana");
        when(usuarioRepository.buscarPorEmail("ana@example.com")).thenReturn(Optional.of(ana));
        when(usuarioRepository.buscarPorEmail("nadie@example.com")).thenReturn(Optional.empty());

        CredencialesInvalidasException contrasenaMala = assertThrows(CredencialesInvalidasException.class,
                () -> servicio.iniciarSesion("ana@example.com", "otra-clave"));
        CredencialesInvalidasException emailInexistente = assertThrows(CredencialesInvalidasException.class,
                () -> servicio.iniciarSesion("nadie@example.com", "clave12345"));

        assertThat(emailInexistente.getMessage()).isEqualTo(contrasenaMala.getMessage());
    }

    @Test
    void unaContrasenaDemasiadoLargaEnElLoginSeTrataComoIncorrecta() {
        Usuario ana = new Usuario("ana@example.com", encoder.encode("clave12345"), "Ana");
        when(usuarioRepository.buscarPorEmail("ana@example.com")).thenReturn(Optional.of(ana));

        assertThrows(CredencialesInvalidasException.class,
                () -> servicio.iniciarSesion("ana@example.com", "a".repeat(73)));

        verifyNoInteractions(jwtService);
    }
}