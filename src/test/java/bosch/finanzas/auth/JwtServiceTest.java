package bosch.finanzas.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import bosch.finanzas.usuario.Usuario;

class JwtServiceTest {

    private static final String CLAVE = "clave-de-pruebas-de-al-menos-32-bytes!!";
    private static final String OTRA_CLAVE = "otra-clave-distinta-de-al-menos-32-bytes!!";

    private JwtEncoder encoder;
    private JwtDecoder decoder;
    private JwtService servicio;
    private Usuario usuario;

    private static SecretKey clave(String texto) {
        return new SecretKeySpec(texto.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    private static JwtDecoder decodificador(String texto) {
        return NimbusJwtDecoder.withSecretKey(clave(texto)).macAlgorithm(MacAlgorithm.HS256).build();
    }

    @BeforeEach
    void preparar() {
        encoder = new NimbusJwtEncoder(new ImmutableSecret<>(clave(CLAVE)));
        decoder = decodificador(CLAVE);
        servicio = new JwtService(encoder, 24);
        usuario = new Usuario("ana@example.com", "hash", "Ana");
        ReflectionTestUtils.setField(usuario, "id", 7L);
    }

    @Test
    void elTokenContieneElIdDelUsuarioYCaducaA24Horas() {
        Jwt jwt = decoder.decode(servicio.generar(usuario).valor());

        assertThat(jwt.getSubject()).isEqualTo("7");
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofHours(24));
    }

    @Test
    void unTokenFirmadoConOtraClaveSeRechaza() {
        String token = servicio.generar(usuario).valor();

        assertThrows(JwtException.class, () -> decodificador(OTRA_CLAVE).decode(token));
    }

    @Test
    void unTokenConLaFirmaManipuladaSeRechaza() {
        String token = servicio.generar(usuario).valor();
        int posicion = token.lastIndexOf('.') + 5; // un carácter del medio de la firma
        char distinto = (token.charAt(posicion) == 'A') ? 'B' : 'A';
        String manipulado = token.substring(0, posicion) + distinto + token.substring(posicion + 1);

        assertThrows(JwtException.class, () -> decoder.decode(manipulado));
    }

    @Test
    void unTokenCaducadoSeRechaza() {
        Instant hace2Horas = Instant.now().minus(2, ChronoUnit.HOURS);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("7")
                .issuedAt(hace2Horas)
                .expiresAt(hace2Horas.plus(1, ChronoUnit.HOURS))
                .build();
        String caducado = encoder.encode(
                JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();

        assertThrows(JwtException.class, () -> decoder.decode(caducado));
    }
}