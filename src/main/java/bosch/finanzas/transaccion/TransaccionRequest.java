package bosch.finanzas.transaccion;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record TransaccionRequest(
        @NotNull(message = "La categoría es obligatoria")
        Long categoriaId,

        @NotNull(message = "El importe es obligatorio")
        @Positive(message = "El importe debe ser mayor que cero")
        @Digits(integer = 10, fraction = 2,
                message = "El importe admite como máximo 10 enteros y 2 decimales")
        BigDecimal importe,

        @NotNull(message = "La fecha es obligatoria")
        LocalDate fecha,

        @Size(max = 255, message = "La descripción admite como máximo 255 caracteres")
        String descripcion) {
}