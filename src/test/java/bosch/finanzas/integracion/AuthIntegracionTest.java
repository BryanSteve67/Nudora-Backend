package bosch.finanzas.integracion;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Locale;

import org.junit.jupiter.api.Test;

import bosch.finanzas.integracion.ClienteApi.Respuesta;

class AuthIntegracionTest extends IntegracionBase {

    @Test
    void elRegistroGuardaUnHashBcryptYCreaLas13CategoriasIniciales() {
        Respuesta r = registrar(emailUnico(), CONTRASENA);

        assertThat(r.estado()).isEqualTo(201);
        assertThat(r.cuerpo()).doesNotContain("contrasena").doesNotContain("hash");
        long id = r.numero("$.id");

        String hash = jdbc.queryForObject("select password_hash from usuarios where id = ?", String.class, id);
        assertThat(hash).hasSize(60).startsWith("$2").isNotEqualTo(CONTRASENA);

        Integer gastos = jdbc.queryForObject(
                "select count(*) from categorias where usuario_id = ? and tipo = 'GASTO'", Integer.class, id);
        Integer ingresos = jdbc.queryForObject(
                "select count(*) from categorias where usuario_id = ? and tipo = 'INGRESO'", Integer.class, id);
        assertThat(gastos).isEqualTo(9);
        assertThat(ingresos).isEqualTo(4);
    }

    @Test
    void elEmailSeGuardaEnMinusculas() {
        String email = emailUnico();

        Respuesta r = registrar(email.toUpperCase(Locale.ROOT), CONTRASENA);

        assertThat(r.estado()).isEqualTo(201);
        assertThat(r.texto("$.email")).isEqualTo(email);
    }

    @Test
    void unEmailDuplicadoSeRechazaAunqueCambienLasMayusculas() {
        String email = emailUnico();
        assertThat(registrar(email, CONTRASENA).estado()).isEqualTo(201);

        Respuesta repetido = registrar(email.toUpperCase(Locale.ROOT), CONTRASENA);

        assertThat(repetido.estado()).isEqualTo(409);
        Integer usuarios = jdbc.queryForObject(
                "select count(*) from usuarios where lower(email) = ?", Integer.class, email);
        assertThat(usuarios).isEqualTo(1);
    }

    @Test
    void elLoginDevuelveUnTokenBearerConCaducidad() {
        Sesion sesion = nuevaSesion();

        Respuesta login = iniciarSesion(sesion.email(), CONTRASENA);

        assertThat(login.estado()).isEqualTo(200);
        assertThat(login.texto("$.tipo")).isEqualTo("Bearer");
        assertThat(login.texto("$.token").split("\\.")).hasSize(3);
        assertThat(login.texto("$.caducaEn")).isNotBlank();
    }

    @Test
    void elLoginFallaConElMismoMensajeParaEmailInexistenteYContrasenaIncorrecta() {
        Sesion sesion = nuevaSesion();

        Respuesta contrasenaMala = iniciarSesion(sesion.email(), "contrasena-incorrecta");
        Respuesta emailInexistente = iniciarSesion(emailUnico(), CONTRASENA);

        assertThat(contrasenaMala.estado()).isEqualTo(401);
        assertThat(emailInexistente.estado()).isEqualTo(401);
        assertThat(emailInexistente.texto("$.detail")).isEqualTo(contrasenaMala.texto("$.detail"));
    }

    @Test
    void laContrasenaDebeTenerEntre8Y72Caracteres() {
        Respuesta corta = registrar(emailUnico(), "1234567");
        assertThat(corta.estado()).isEqualTo(400);
        assertThat(corta.texto("$.errores.contrasena")).isNotBlank();

        assertThat(registrar(emailUnico(), "12345678").estado()).isEqualTo(201);

        Respuesta larga = registrar(emailUnico(), "a".repeat(73));
        assertThat(larga.estado()).isEqualTo(400);
        assertThat(larga.texto("$.errores.contrasena")).isNotBlank();
    }
}