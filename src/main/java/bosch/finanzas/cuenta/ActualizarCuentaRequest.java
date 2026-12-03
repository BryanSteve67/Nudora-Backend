package bosch.finanzas.cuenta;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ActualizarCuentaRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 60, message = "El nombre admite como máximo 60 caracteres")
        String nombre,

        @NotNull(message = "El saldo inicial es obligatorio")
        @Digits(integer = 10, fraction = 2,
                message = "El saldo admite como máximo 10 enteros y 2 decimales")
        BigDecimal saldoInicial) {
}