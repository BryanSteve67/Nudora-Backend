package bosch.finanzas.cuenta;

import java.math.BigDecimal;

public record CuentaConSaldo(Cuenta cuenta, BigDecimal saldo) {
}