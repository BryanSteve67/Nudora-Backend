package bosch.finanzas.integracion;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import bosch.finanzas.integracion.ClienteApi.Respuesta;

class ReglasNegocioIntegracionTest extends IntegracionBase {

    private String cuerpo(long categoriaId, String importe) {
        return """
                {"categoriaId":%d,"importe":%s,"fecha":"2026-11-09","descripcion":"Prueba IT"}"""
                .formatted(categoriaId, importe);
    }

    private BigDecimal saldo(Sesion s, long cuentaId) {
        Respuesta r = api.get("/api/cuentas/" + cuentaId, s.token());
        assertThat(r.estado()).as("obtener cuenta: %s", r.cuerpo()).isEqualTo(200);
        return r.decimal("$.saldo");
    }

    private long transaccionOk(Sesion s, long cuentaId, long categoriaId, String importe) {
        Respuesta r = crearTransaccion(s, cuentaId, categoriaId, importe);
        assertThat(r.estado()).as("crear transacción: %s", r.cuerpo()).isEqualTo(201);
        return r.numero("$.id");
    }

    private int contar(String sql, Object... args) {
        Integer n = jdbc.queryForObject(sql, Integer.class, args);
        return n;
    }

    // ---------------------------------------------------------------- saldo

    @Test
    void elSaldoEsSaldoInicialMasIngresosMenosGastos() {
        Sesion s = nuevaSesion();
        long cuenta = crearCuenta(s, "Principal", "100.00");
        assertThat(saldo(s, cuenta)).isEqualByComparingTo("100.00");

        transaccionOk(s, cuenta, categoriaId(s, "Inversiones"), "250.00");
        transaccionOk(s, cuenta, categoriaId(s, "Vivienda"), "30.50");

        assertThat(saldo(s, cuenta)).isEqualByComparingTo("319.50");
        Respuesta lista = api.get("/api/cuentas", s.token());
        assertThat(lista.decimal("$[0].saldo")).isEqualByComparingTo("319.50");
    }

    @Test
    void elSaldoInicialPuedeSerNegativo() {
        Sesion s = nuevaSesion();
        long cuenta = crearCuenta(s, "Deuda", "-50.00");

        transaccionOk(s, cuenta, categoriaId(s, "Vivienda"), "20.00");

        assertThat(saldo(s, cuenta)).isEqualByComparingTo("-70.00");
    }

    @Test
    void cadaCuentaTieneSuPropioSaldo() {
        Sesion s = nuevaSesion();
        long uno = crearCuenta(s, "Uno", "10.00");
        long dos = crearCuenta(s, "Dos", "20.00");

        transaccionOk(s, uno, categoriaId(s, "Inversiones"), "5.00");

        assertThat(saldo(s, uno)).isEqualByComparingTo("15.00");
        assertThat(saldo(s, dos)).isEqualByComparingTo("20.00");
    }

    @Test
    void elTipoDeLaTransaccionSaleDeLaCategoria() {
        Sesion s = nuevaSesion();
        long cuenta = crearCuenta(s, "Principal", "0");

        Respuesta gasto = crearTransaccion(s, cuenta, categoriaId(s, "Vivienda"), "10.00");
        Respuesta ingreso = crearTransaccion(s, cuenta, categoriaId(s, "Inversiones"), "10.00");

        assertThat(gasto.texto("$.tipo")).isEqualTo("GASTO");
        assertThat(gasto.texto("$.categoriaNombre")).isEqualTo("Vivienda");
        assertThat(gasto.numero("$.cuentaId")).isEqualTo(cuenta);
        assertThat(ingreso.texto("$.tipo")).isEqualTo("INGRESO");
    }

    @Test
    void modificarUnaTransaccionRecalculaElSaldo() {
        Sesion s = nuevaSesion();
        long cuenta = crearCuenta(s, "Principal", "100.00");
        long vivienda = categoriaId(s, "Vivienda");
        long inversiones = categoriaId(s, "Inversiones");
        transaccionOk(s, cuenta, inversiones, "250.00");
        long gasto = transaccionOk(s, cuenta, vivienda, "30.50");
        String ruta = "/api/cuentas/" + cuenta + "/transacciones/" + gasto;

        // 1) Cambia el importe del gasto: 100 + 250 - 50.50
        Respuesta cambioImporte = api.put(ruta, cuerpo(vivienda, "50.50"), s.token());
        assertThat(cambioImporte.estado()).as(cambioImporte.cuerpo()).isEqualTo(200);
        assertThat(saldo(s, cuenta)).isEqualByComparingTo("299.50");

        // 2) El mismo movimiento pasa a ser un ingreso: 100 + 250 + 50.50
        Respuesta cambioCategoria = api.put(ruta, cuerpo(inversiones, "50.50"), s.token());
        assertThat(cambioCategoria.estado()).as(cambioCategoria.cuerpo()).isEqualTo(200);
        assertThat(cambioCategoria.texto("$.tipo")).isEqualTo("INGRESO");
        assertThat(saldo(s, cuenta)).isEqualByComparingTo("400.50");
    }

    @Test
    void borrarUnaTransaccionRecalculaElSaldo() {
        Sesion s = nuevaSesion();
        long cuenta = crearCuenta(s, "Principal", "100.00");
        transaccionOk(s, cuenta, categoriaId(s, "Inversiones"), "250.00");
        long gasto = transaccionOk(s, cuenta, categoriaId(s, "Vivienda"), "30.50");

        Respuesta borrado = api.delete("/api/cuentas/" + cuenta + "/transacciones/" + gasto, s.token());

        assertThat(borrado.estado()).isEqualTo(204);
        assertThat(saldo(s, cuenta)).isEqualByComparingTo("350.00");
        assertThat(api.get("/api/cuentas/" + cuenta + "/transacciones", s.token()).tamano()).isEqualTo(1);
    }

    // ---------------------------------------------------- borrado de cuentas

    @Test
    void unaCuentaConTransaccionesNoSeBorraSinConfirmar() {
        Sesion s = nuevaSesion();
        long cuenta = crearCuenta(s, "Principal", "0");
        transaccionOk(s, cuenta, categoriaId(s, "Vivienda"), "10.00");

        Respuesta r = api.delete("/api/cuentas/" + cuenta, s.token());

        assertThat(r.estado()).isEqualTo(409);
        assertThat(api.get("/api/cuentas/" + cuenta, s.token()).estado()).isEqualTo(200);
        assertThat(contar("select count(*) from transacciones where cuenta_id = ?", cuenta)).isEqualTo(1);
    }

    @Test
    void confirmarBorraLaCuentaConSusTransaccionesPeroConservaLasCategorias() {
        Sesion s = nuevaSesion();
        long cuenta = crearCuenta(s, "Principal", "0");
        transaccionOk(s, cuenta, categoriaId(s, "Vivienda"), "10.00");

        Respuesta r = api.delete("/api/cuentas/" + cuenta + "?confirmar=true", s.token());

        assertThat(r.estado()).isEqualTo(204);
        assertThat(api.get("/api/cuentas/" + cuenta, s.token()).estado()).isEqualTo(404);
        assertThat(contar("select count(*) from transacciones where cuenta_id = ?", cuenta)).isZero();
        assertThat(api.get("/api/categorias", s.token()).tamano()).isEqualTo(13);
    }

    @Test
    void unaCuentaSinTransaccionesSeBorraSinConfirmar() {
        Sesion s = nuevaSesion();
        long cuenta = crearCuenta(s, "Vacía", "0");

        assertThat(api.delete("/api/cuentas/" + cuenta, s.token()).estado()).isEqualTo(204);
        assertThat(api.get("/api/cuentas/" + cuenta, s.token()).estado()).isEqualTo(404);
    }

    // ------------------------------------------------- borrado de categorías

    @Test
    void unaCategoriaConTransaccionesNoSePuedeBorrar() {
        Sesion s = nuevaSesion();
        long cuenta = crearCuenta(s, "Principal", "0");
        long vivienda = categoriaId(s, "Vivienda");
        transaccionOk(s, cuenta, vivienda, "10.00");

        Respuesta r = api.delete("/api/categorias/" + vivienda, s.token());

        assertThat(r.estado()).isEqualTo(409);
        assertThat(api.get("/api/categorias/" + vivienda, s.token()).estado()).isEqualTo(200);
    }

    @Test
    void unaCategoriaSinTransaccionesSeBorra() {
        Sesion s = nuevaSesion();
        long vivienda = categoriaId(s, "Vivienda");

        assertThat(api.delete("/api/categorias/" + vivienda, s.token()).estado()).isEqualTo(204);
        assertThat(api.get("/api/categorias/" + vivienda, s.token()).estado()).isEqualTo(404);
        assertThat(api.get("/api/categorias", s.token()).tamano()).isEqualTo(12);
    }

    @Test
    void trasBorrarLaCuentaLaCategoriaYaSePuedeBorrar() {
        Sesion s = nuevaSesion();
        long cuenta = crearCuenta(s, "Principal", "0");
        long vivienda = categoriaId(s, "Vivienda");
        transaccionOk(s, cuenta, vivienda, "10.00");
        assertThat(api.delete("/api/categorias/" + vivienda, s.token()).estado()).isEqualTo(409);

        api.delete("/api/cuentas/" + cuenta + "?confirmar=true", s.token());

        assertThat(api.delete("/api/categorias/" + vivienda, s.token()).estado()).isEqualTo(204);
    }

    // ------------------------------------------------------------ duplicados

    @Test
    void noSePuedenRepetirNombresDeCuentaPeroOtroUsuarioPuedeUsarElMismo() {
        Sesion a = nuevaSesion();
        Sesion b = nuevaSesion();
        crearCuenta(a, "Principal", "0");

        Respuesta repetida = api.post("/api/cuentas", """
                {"nombre":"Principal","saldoInicial":0}""", a.token());
        Respuesta deOtro = api.post("/api/cuentas", """
                {"nombre":"Principal","saldoInicial":0}""", b.token());

        assertThat(repetida.estado()).isEqualTo(409);
        assertThat(deOtro.estado()).isEqualTo(201);
    }

    @Test
    void unaCategoriaPuedeLlamarseIgualComoIngresoYComoGastoPeroNoRepetirseEnElMismoTipo() {
        Sesion s = nuevaSesion();
        String gasto = """
                {"nombre":"Regalos extra","tipo":"GASTO"}""";
        String ingreso = """
                {"nombre":"Regalos extra","tipo":"INGRESO"}""";

        assertThat(api.post("/api/categorias", gasto, s.token()).estado()).isEqualTo(201);
        assertThat(api.post("/api/categorias", ingreso, s.token()).estado()).isEqualTo(201);
        assertThat(api.post("/api/categorias", gasto, s.token()).estado()).isEqualTo(409);
        // Una de las 13 iniciales también cuenta como duplicado
        Respuesta inicial = api.post("/api/categorias", """
                {"nombre":"Vivienda","tipo":"GASTO"}""", s.token());
        assertThat(inicial.estado()).isEqualTo(409);
    }

    @Test
    void renombrarUnaCategoriaAUnNombreYaUsadoDaConflicto() {
        Sesion s = nuevaSesion();
        Respuesta nueva = api.post("/api/categorias", """
                {"nombre":"Regalos extra","tipo":"GASTO"}""", s.token());
        assertThat(nueva.estado()).isEqualTo(201);

        Respuesta r = api.put("/api/categorias/" + nueva.numero("$.id"), """
                {"nombre":"Vivienda"}""", s.token());

        assertThat(r.estado()).as(r.cuerpo()).isEqualTo(409);
    }

    // ------------------------------------------------ validación de importes

    @Test
    void unaTransaccionInvalidaDa400YNoSeGuardaNada() {
        Sesion s = nuevaSesion();
        long cuenta = crearCuenta(s, "Principal", "0");
        long v = categoriaId(s, "Vivienda");

        List<String> invalidas = List.of(
                """
                {"categoriaId":%d,"importe":0,"fecha":"2026-11-09"}""".formatted(v),
                """
                {"categoriaId":%d,"importe":-5,"fecha":"2026-11-09"}""".formatted(v),
                """
                {"categoriaId":%d,"importe":1.234,"fecha":"2026-11-09"}""".formatted(v),
                """
                {"categoriaId":%d,"importe":12345678901.00,"fecha":"2026-11-09"}""".formatted(v),
                """
                {"categoriaId":%d,"importe":"abc","fecha":"2026-11-09"}""".formatted(v),
                """
                {"categoriaId":%d,"fecha":"2026-11-09"}""".formatted(v),
                """
                {"categoriaId":%d,"importe":10}""".formatted(v),
                """
                {"categoriaId":%d,"importe":10,"fecha":"09/11/2026"}""".formatted(v),
                """
                {"importe":10,"fecha":"2026-11-09"}""");

        for (String caso : invalidas) {
            Respuesta r = api.post("/api/cuentas/" + cuenta + "/transacciones", caso, s.token());
            assertThat(r.estado()).as("cuerpo: %s -> respuesta: %s", caso, r.cuerpo()).isEqualTo(400);
        }
        assertThat(contar("select count(*) from transacciones where cuenta_id = ?", cuenta)).isZero();
    }

    @Test
    void losLimitesValidosSeAceptanYLaDescripcionEsOpcional() {
        Sesion s = nuevaSesion();
        long cuenta = crearCuenta(s, "Principal", "0");
        long v = categoriaId(s, "Vivienda");

        Respuesta minimo = api.post("/api/cuentas/" + cuenta + "/transacciones", """
                {"categoriaId":%d,"importe":0.01,"fecha":"2026-11-09"}""".formatted(v), s.token());
        Respuesta maximo = crearTransaccion(s, cuenta, v, "9999999999.99");

        assertThat(minimo.estado()).as(minimo.cuerpo()).isEqualTo(201);
        assertThat(maximo.estado()).as(maximo.cuerpo()).isEqualTo(201);
        String descripcion = jdbc.queryForObject(
                "select descripcion from transacciones where id = ?", String.class, minimo.numero("$.id"));
        assertThat(descripcion).isNull();
    }
}