package bosch.finanzas.integracion;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import bosch.finanzas.integracion.ClienteApi.Respuesta;

class AislamientoIntegracionTest extends IntegracionBase {

    private Sesion a;
    private Sesion b;
    private long cuentaA;
    private long categoriaA;
    private long transaccionA;

    @BeforeEach
    void crearDatosDeA() {
        a = nuevaSesion();
        b = nuevaSesion();
        cuentaA = crearCuenta(a, "Cuenta A", "100");
        categoriaA = categoriaId(a, "Vivienda");
        Respuesta t = crearTransaccion(a, cuentaA, categoriaA, "10.00");
        assertThat(t.estado()).isEqualTo(201);
        transaccionA = t.numero("$.id");
    }

    @Test
    void bNoVeNiListaNadaDeA() {
        assertThat(api.get("/api/cuentas", b.token()).tamano()).isZero();
        assertThat(api.get("/api/cuentas/" + cuentaA, b.token()).estado()).isEqualTo(404);
        assertThat(api.get("/api/cuentas/" + cuentaA + "/transacciones", b.token()).estado()).isEqualTo(404);
    }

    @Test
    void bNoPuedeModificarNiBorrarLaCuentaDeA() {
        Respuesta put = api.put("/api/cuentas/" + cuentaA, """
                {"nombre":"Robada","saldoInicial":0}""", b.token());
        Respuesta borrado = api.delete("/api/cuentas/" + cuentaA + "?confirmar=true", b.token());

        assertThat(put.estado()).isEqualTo(404);
        assertThat(borrado.estado()).isEqualTo(404);

        Respuesta intacta = api.get("/api/cuentas/" + cuentaA, a.token());
        assertThat(intacta.estado()).isEqualTo(200);
        assertThat(intacta.texto("$.nombre")).isEqualTo("Cuenta A");
        assertThat(intacta.decimal("$.saldo")).isEqualByComparingTo("90.00");
    }

    @Test
    void bNoPuedeAnadirTransaccionesALaCuentaDeA() {
        long categoriaB = categoriaId(b, "Vivienda");

        Respuesta r = crearTransaccion(b, cuentaA, categoriaB, "5.00");

        assertThat(r.estado()).isEqualTo(404);
        Integer total = jdbc.queryForObject(
                "select count(*) from transacciones where cuenta_id = ?", Integer.class, cuentaA);
        assertThat(total).isEqualTo(1); // solo la de A
    }

    @Test
    void bNoPuedeUsarUnaCategoriaDeAEnSuPropiaCuenta() {
        long cuentaB = crearCuenta(b, "Cuenta B", "50");

        Respuesta r = crearTransaccion(b, cuentaB, categoriaA, "5.00");

        assertThat(r.estado()).isEqualTo(400);
        assertThat(r.texto("$.errores.categoriaId")).isNotBlank();
        Integer total = jdbc.queryForObject(
                "select count(*) from transacciones where cuenta_id = ?", Integer.class, cuentaB);
        assertThat(total).isZero();
    }

    @Test
    void bNoPuedeModificarNiBorrarUnaTransaccionDeA() {
        String ruta = "/api/cuentas/" + cuentaA + "/transacciones/" + transaccionA;
        long categoriaB = categoriaId(b, "Vivienda");

        Respuesta put = api.put(ruta, """
                {"categoriaId":%d,"importe":999,"fecha":"2026-11-09","descripcion":"Manipulada"}"""
                .formatted(categoriaB), b.token());
        Respuesta borrado = api.delete(ruta, b.token());

        assertThat(put.estado()).isEqualTo(404);
        assertThat(borrado.estado()).isEqualTo(404);

        Respuesta intacta = api.get(ruta, a.token());
        assertThat(intacta.estado()).isEqualTo(200);
        assertThat(intacta.decimal("$.importe")).isEqualByComparingTo("10.00");
    }

    @Test
    void bNoVeNiTocaLasCategoriasDeA() {
        String ruta = "/api/categorias/" + categoriaA;

        assertThat(api.get(ruta, b.token()).estado()).isEqualTo(404);
        assertThat(api.put(ruta, """
                {"nombre":"Renombrada"}""", b.token()).estado()).isEqualTo(404);
        assertThat(api.delete(ruta, b.token()).estado()).isEqualTo(404);

        Respuesta intacta = api.get(ruta, a.token());
        assertThat(intacta.estado()).isEqualTo(200);
        assertThat(intacta.texto("$.nombre")).isEqualTo("Vivienda");
    }
}