package bosch.finanzas.categoria;

import java.time.Instant;

public record CategoriaResponse(Long id, String nombre, TipoCategoria tipo, Instant creadoEn) {

    public static CategoriaResponse desde(Categoria categoria) {
        return new CategoriaResponse(
                categoria.getId(), categoria.getNombre(), categoria.getTipo(), categoria.getCreadoEn());
    }
}