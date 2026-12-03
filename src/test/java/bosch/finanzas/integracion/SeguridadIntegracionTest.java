package bosch.finanzas.integracion;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import bosch.finanzas.integracion.ClienteApi.Respuesta;

class SeguridadIntegracionTest extends IntegracionBase {

    @Value("${app.jwt.secret}")
    String secreto;

    /** Fabrica un token con la clave y las fechas que se indiquen. */
    private String fabricarToken(String clave, long usuarioId, Instant emision, Instant caducidad) {
        SecretKey k = new SecretKeySpec(clave.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(k));
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(String.valueOf(usuarioId))
                .issuedAt(emision)
                .expiresAt(caducidad)
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }

    @Test
    void healthEsPublicoYSoloDiceElEstado() {
        Respuesta r = api.get("/api/health", null);

        assertThat(r.estado()).isEqualTo(200);
        assertThat(r.texto("$.estado")).isEqualTo("OK");
        assertThat(r.cuerpo()).doesNotContain("finanzas");
    }

    @Test
    void sinTokenLasRutasProtegidasDan401() {
        for (String ruta : List.of("/api/cuentas", "/api/categorias", "/api/usuarios/me",
                "/api/cuentas/1/transacciones")) {
            assertThat(api.get(ruta, null).estado()).as("GET " + ruta).isEqualTo(401);
        }
        Respuesta escritura = api.post("/api/cuentas", """
                {"nombre":"Sin token","saldoInicial":0}""", null);
        assertThat(escritura.estado()).isEqualTo(401);
        assertThat(escritura.numero("$.status")).isEqualTo(401);
    }

    @Test
    void unTokenFalsoDa401() {
        assertThat(api.get("/api/cuentas", "abc.def.ghi").estado()).isEqualTo(401);
    }

    @Test
    void unTokenConLaFirmaManipuladaDa401() {
        Sesion sesion = nuevaSesion();
        String token = sesion.token();
        int posicion = token.lastIndexOf('.') + 5; // un carácter del medio de la firma
        char distinto = (token.charAt(posicion) == 'A') ? 'B' : 'A';
        String manipulado = token.substring(0, posicion) + distinto + token.substring(posicion + 1);

        assertThat(api.get("/api/cuentas", token).estado()).isEqualTo(200);
        assertThat(api.get("/api/cuentas", manipulado).estado()).isEqualTo(401);
    }

    @Test
    void unTokenFabricadoConLaClaveCorrectaYVigenteSeAcepta() {
        Sesion sesion = nuevaSesion();
        Instant ahora = Instant.now();

        String token = fabricarToken(secreto, sesion.id(), ahora, ahora.plus(1, ChronoUnit.HOURS));

        assertThat(api.get("/api/cuentas", token).estado()).isEqualTo(200);
    }

    @Test
    void unTokenCaducadoDa401() {
        Sesion sesion = nuevaSesion();
        Instant hace2Horas = Instant.now().minus(2, ChronoUnit.HOURS);

        String caducado = fabricarToken(secreto, sesion.id(), hace2Horas, hace2Horas.plus(1, ChronoUnit.HOURS));

        assertThat(api.get("/api/cuentas", caducado).estado()).isEqualTo(401);
    }

    @Test
    void unTokenFirmadoConOtraClaveDa401() {
        Sesion sesion = nuevaSesion();
        Instant ahora = Instant.now();

        String ajeno = fabricarToken("otra-clave-distinta-de-al-menos-32-bytes!!", sesion.id(),
                ahora, ahora.plus(1, ChronoUnit.HOURS));

        assertThat(api.get("/api/cuentas", ajeno).estado()).isEqualTo(401);
    }

    @Test
    void unTokenValidoDeUnUsuarioBorradoNoDaAccesoANada() {
        Sesion sesion = nuevaSesion();
        jdbc.update("delete from usuarios where id = ?", sesion.id());

        assertThat(api.get("/api/usuarios/me", sesion.token()).estado()).isEqualTo(404);
        Respuesta cuentas = api.get("/api/cuentas", sesion.token());
        assertThat(cuentas.estado()).isEqualTo(200);
        assertThat(cuentas.tamano()).isZero();
    }

    @Test
    void lasRutasAntiguasConUsuarioIdYaNoExisten() {
        Sesion sesion = nuevaSesion();

        Respuesta r = api.get("/api/usuarios/" + sesion.id() + "/cuentas", sesion.token());

        assertThat(r.estado()).isEqualTo(404);
    }
}