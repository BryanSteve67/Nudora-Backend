package bosch.finanzas.integracion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.Locale;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;

class RestriccionesBdIntegracionTest extends IntegracionBase {

    // ---------- ayudas: insertan directamente con SQL (los emails it-...@test.local se limpian solos)

    private long usuario() {
        return jdbc.queryForObject("""
                insert into usuarios (email, password_hash, nombre) values (?, 'hash', 'Usuario SQL')
                returning id""", Long.class, emailUnico());
    }

    private long cuenta(long usuarioId, String nombre) {
        return jdbc.queryForObject("""
                insert into cuentas (usuario_id, nombre) values (?, ?) returning id""",
                Long.class, usuarioId, nombre);
    }

    private long categoria(long usuarioId, String nombre, String tipo) {
        return jdbc.queryForObject("""
                insert into categorias (usuario_id, nombre, tipo) values (?, ?, ?) returning id""",
                Long.class, usuarioId, nombre, tipo);
    }

    private long transaccion(long cuentaId, long categoriaId, String importe) {
        return jdbc.queryForObject("""
                insert into transacciones (cuenta_id, categoria_id, importe, fecha)
                values (?, ?, ?, date '2026-11-09') returning id""",
                Long.class, cuentaId, categoriaId, new BigDecimal(importe));
    }

    private int contar(String tabla, String columna, long valor) {
        Integer n = jdbc.queryForObject(
                "select count(*) from " + tabla + " where " + columna + " = ?", Integer.class, valor);
        return n;
    }

    /** La sentencia debe ser rechazada por la BD, y el mensaje debe nombrar la restricción. */
    private void rechaza(String restriccion, String sql, Object... args) {
        assertThatThrownBy(() -> jdbc.update(sql, args))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining(restriccion);
    }

    // ------------------------------------------------------------- usuarios

    @Test
    void elEmailDebeTenerArrobaYAlgoAntes() {
        String sql = "insert into usuarios (email, password_hash, nombre) values (?, 'h', 'N')";

        rechaza("ck_usuarios_email", sql, "sinarroba");
        rechaza("ck_usuarios_email", sql, "@sinnombre.com");
    }

    @Test
    void elEmailEsUnicoSinDistinguirMayusculas() {
        String email = emailUnico();
        String sql = "insert into usuarios (email, password_hash, nombre) values (?, 'h', 'N')";
        jdbc.update(sql, email);

        rechaza("ux_usuarios_email", sql, email.toUpperCase(Locale.ROOT));
    }

    @Test
    void losCamposObligatoriosDeUsuarioNoAdmitenNulos() {
        rechaza("email", "insert into usuarios (email, password_hash, nombre) values (null, 'h', 'N')");
        rechaza("password_hash",
                "insert into usuarios (email, password_hash, nombre) values ('it-nulo@test.local', null, 'N')");
        rechaza("nombre",
                "insert into usuarios (email, password_hash, nombre) values ('it-nulo@test.local', 'h', null)");
    }

    // --------------------------------------------------------------- cuentas

    @Test
    void unaCuentaNoAdmiteNombreEnBlancoNiRepetidoPeroOtroUsuarioPuedeUsarElMismo() {
        long a = usuario();
        long b = usuario();
        cuenta(a, "Principal");

        rechaza("ck_cuentas_nombre", "insert into cuentas (usuario_id, nombre) values (?, '   ')", a);
        rechaza("uq_cuentas_usuario_nombre", "insert into cuentas (usuario_id, nombre) values (?, 'Principal')", a);
        assertThat(cuenta(b, "Principal")).isPositive();
    }

    @Test
    void unaCuentaDebePertenecerAUnUsuarioQueExiste() {
        rechaza("fk_cuentas_usuario",
                "insert into cuentas (usuario_id, nombre) values (-1, 'Huérfana')");
    }

    @Test
    void elSaldoInicialVaPorDefectoACeroYAdmiteNegativos() {
        long u = usuario();
        long sinSaldo = cuenta(u, "Sin saldo");
        long deuda = jdbc.queryForObject("""
                insert into cuentas (usuario_id, nombre, saldo_inicial) values (?, 'Deuda', -50.00)
                returning id""", Long.class, u);

        BigDecimal cero = jdbc.queryForObject(
                "select saldo_inicial from cuentas where id = ?", BigDecimal.class, sinSaldo);
        BigDecimal negativo = jdbc.queryForObject(
                "select saldo_inicial from cuentas where id = ?", BigDecimal.class, deuda);
        assertThat(cero).isEqualByComparingTo("0");
        assertThat(negativo).isEqualByComparingTo("-50.00");
    }

    // ------------------------------------------------------------ categorias

    @Test
    void unaCategoriaSoloAdmiteIngresoOGasto() {
        long u = usuario();

        rechaza("ck_categorias_tipo",
                "insert into categorias (usuario_id, nombre, tipo) values (?, 'X', 'OTRO')", u);
        rechaza("ck_categorias_tipo",
                "insert into categorias (usuario_id, nombre, tipo) values (?, 'X', 'gasto')", u);
    }

    @Test
    void unaCategoriaNoAdmiteNombreEnBlancoNiRepetidoEnElMismoTipo() {
        long u = usuario();
        categoria(u, "Otros", "GASTO");

        rechaza("ck_categorias_nombre",
                "insert into categorias (usuario_id, nombre, tipo) values (?, '  ', 'GASTO')", u);
        rechaza("uq_categorias_usuario_nombre_tipo",
                "insert into categorias (usuario_id, nombre, tipo) values (?, 'Otros', 'GASTO')", u);
        assertThat(categoria(u, "Otros", "INGRESO")).isPositive(); // mismo nombre, otro tipo: permitido
    }

    // ---------------------------------------------------------- transacciones

    @Test
    void elImporteDebeSerMayorQueCero() {
        long u = usuario();
        long c = cuenta(u, "Principal");
        long k = categoria(u, "Vivienda", "GASTO");
        String sql = "insert into transacciones (cuenta_id, categoria_id, importe, fecha) "
                + "values (?, ?, ?, date '2026-11-09')";

        rechaza("ck_transacciones_importe", sql, c, k, BigDecimal.ZERO);
        rechaza("ck_transacciones_importe", sql, c, k, new BigDecimal("-1.00"));
        assertThat(transaccion(c, k, "0.01")).isPositive();
    }

    @Test
    void unaTransaccionNecesitaCuentaCategoriaYFechaExistentes() {
        long u = usuario();
        long c = cuenta(u, "Principal");
        long k = categoria(u, "Vivienda", "GASTO");

        rechaza("fk_transacciones_cuenta", """
                insert into transacciones (cuenta_id, categoria_id, importe, fecha)
                values (-1, ?, 1, date '2026-11-09')""", k);
        rechaza("fk_transacciones_categoria", """
                insert into transacciones (cuenta_id, categoria_id, importe, fecha)
                values (?, -1, 1, date '2026-11-09')""", c);
        rechaza("fecha", """
                insert into transacciones (cuenta_id, categoria_id, importe, fecha)
                values (?, ?, 1, null)""", c, k);
    }

    @Test
    void elImporteTieneComoMaximo10EnterosY2Decimales() {
        long u = usuario();
        long c = cuenta(u, "Principal");
        long k = categoria(u, "Vivienda", "GASTO");

        assertThat(transaccion(c, k, "9999999999.99")).isPositive();
        assertThatThrownBy(() -> transaccion(c, k, "10000000000.00"))
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    void laDescripcionEsOpcionalYElImporteConservaSusDecimales() {
        long u = usuario();
        long c = cuenta(u, "Principal");
        long k = categoria(u, "Vivienda", "GASTO");

        long id = transaccion(c, k, "10.10");

        BigDecimal importe = jdbc.queryForObject(
                "select importe from transacciones where id = ?", BigDecimal.class, id);
        String descripcion = jdbc.queryForObject(
                "select descripcion from transacciones where id = ?", String.class, id);
        assertThat(importe).isEqualByComparingTo("10.10");
        assertThat(descripcion).isNull();
    }

    // -------------------------------------------------------------- cascadas

    @Test
    void unaCategoriaConTransaccionesNoSePuedeBorrarEnLaBd() {
        long u = usuario();
        long c = cuenta(u, "Principal");
        long k = categoria(u, "Vivienda", "GASTO");
        transaccion(c, k, "10.00");

        rechaza("fk_transacciones_categoria", "delete from categorias where id = ?", k);

        assertThat(contar("categorias", "id", k)).isEqualTo(1);
    }

    @Test
    void borrarUnaCuentaBorraSusTransaccionesPeroNoSusCategorias() {
        long u = usuario();
        long c = cuenta(u, "Principal");
        long k = categoria(u, "Vivienda", "GASTO");
        transaccion(c, k, "10.00");

        jdbc.update("delete from cuentas where id = ?", c);

        assertThat(contar("transacciones", "cuenta_id", c)).isZero();
        assertThat(contar("categorias", "id", k)).isEqualTo(1);
    }

    @Test
    void borrarUnUsuarioBorraTodoLoSuyo() {
        long u = usuario();
        long c = cuenta(u, "Principal");
        long k = categoria(u, "Vivienda", "GASTO");
        transaccion(c, k, "10.00");

        jdbc.update("delete from usuarios where id = ?", u);

        assertThat(contar("cuentas", "usuario_id", u)).isZero();
        assertThat(contar("categorias", "usuario_id", u)).isZero();
        assertThat(contar("transacciones", "cuenta_id", c)).isZero();
    }
}