package bosch.finanzas.cuenta;

import java.math.BigDecimal;
import java.time.Instant;

public record CuentaResponse(Long id, String nombre, BigDecimal saldoInicial,
                             BigDecimal saldo, Instant creadoEn) {

    public static CuentaResponse desde(CuentaConSaldo datos) {
        Cuenta cuenta = datos.cuenta();
        return new CuentaResponse(
                cuenta.getId(), cuenta.getNombre(), cuenta.getSaldoInicial(),
                datos.saldo(), cuenta.getCreadoEn());
    }
}