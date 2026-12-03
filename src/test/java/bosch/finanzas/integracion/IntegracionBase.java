package bosch.finanzas.integracion;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import bosch.finanzas.integracion.ClienteApi.Respuesta;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
abstract class IntegracionBase {

    static final String CONTRASENA = "claveprueba123";

    @Value("${local.server.port}")
    int puerto;

    @Autowired
    JdbcTemplate jdbc;

    ClienteApi api;

    record Sesion(String email, long id, String token) {
    }

    @BeforeEach
    void iniciar() {
        limpiar();
        api = new ClienteApi(puerto);
    }

    @AfterEach
    void terminar() {
        limpiar();
    }

    /** Borra los usuarios de prueba (email it-...@test.local). Se niega a actuar fuera de finanzas_test. */
    private void limpiar() {
        String bd = jdbc.queryForObject("select current_database()", String.class);
        if (!"finanzas_test".equals(bd)) {
            throw new IllegalStateException(
                    "Las pruebas de integración solo pueden usar finanzas_test, pero la BD es: " + bd);
        }
        // Primero las transacciones: así el borrado no depende del orden en que PostgreSQL aplique las cascadas
        jdbc.update("""
                delete from transacciones
                where cuenta_id in (
                    select c.id from cuentas c
                    join usuarios u on u.id = c.usuario_id
                    where lower(u.email) like 'it-%@test.local')
                """);
        jdbc.update("delete from usuarios where lower(email) like 'it-%@test.local'");
    }

    String emailUnico() {
        return "it-" + UUID.randomUUID().toString().substring(0, 8) + "@test.local";
    }

    Respuesta registrar(String email, String contrasena) {
        return api.post("/api/auth/registro", """
                {"email":"%s","contrasena":"%s","nombre":"Usuario IT"}""".formatted(email, contrasena), null);
    }

    Respuesta iniciarSesion(String email, String contrasena) {
        return api.post("/api/auth/login", """
                {"email":"%s","contrasena":"%s"}""".formatted(email, contrasena), null);
    }

    /** Registra un usuario nuevo con sus categorías iniciales e inicia sesión. */
    Sesion nuevaSesion() {
        String email = emailUnico();
        Respuesta registro = registrar(email, CONTRASENA);
        assertThat(registro.estado()).as("registro: %s", registro.cuerpo()).isEqualTo(201);
        Respuesta login = iniciarSesion(email, CONTRASENA);
        assertThat(login.estado()).as("login: %s", login.cuerpo()).isEqualTo(200);
        return new Sesion(email, registro.numero("$.id"), login.texto("$.token"));
    }

    /** Solo para nombres que existen en un único tipo, como Vivienda (gasto) o Inversiones (ingreso). */
    long categoriaId(Sesion sesion, String nombre) {
        return api.get("/api/categorias", sesion.token()).idDe(nombre);
    }

    long crearCuenta(Sesion sesion, String nombre, String saldoInicial) {
        Respuesta r = api.post("/api/cuentas", """
                {"nombre":"%s","saldoInicial":%s}""".formatted(nombre, saldoInicial), sesion.token());
        assertThat(r.estado()).as("crear cuenta: %s", r.cuerpo()).isEqualTo(201);
        return r.numero("$.id");
    }

    Respuesta crearTransaccion(Sesion sesion, long cuentaId, long categoriaId, String importe) {
        return api.post("/api/cuentas/" + cuentaId + "/transacciones", """
                {"categoriaId":%d,"importe":%s,"fecha":"2026-11-09","descripcion":"Prueba IT"}"""
                .formatted(categoriaId, importe), sesion.token());
    }
}