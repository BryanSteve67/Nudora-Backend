package bosch.finanzas.transaccion;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import bosch.finanzas.categoria.TipoCategoria;

public record TransaccionResponse(
        Long id,
        Long cuentaId,
        Long categoriaId,
        String categoriaNombre,
        TipoCategoria tipo,
        BigDecimal importe,
        LocalDate fecha,
        String descripcion,
        Instant creadoEn) {

    public static TransaccionResponse desde(Transaccion t) {
        return new TransaccionResponse(
                t.getId(),
                t.getCuenta().getId(),
                t.getCategoria().getId(),
                t.getCategoria().getNombre(),
                t.getCategoria().getTipo(),
                t.getImporte(),
                t.getFecha(),
                t.getDescripcion(),
                t.getCreadoEn());
    }
}