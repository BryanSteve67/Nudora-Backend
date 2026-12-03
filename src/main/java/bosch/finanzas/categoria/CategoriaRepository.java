package bosch.finanzas.categoria;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

    @Query("select c from Categoria c where c.usuario.id = :usuarioId order by c.tipo, c.nombre")
    List<Categoria> buscarPorUsuario(@Param("usuarioId") Long usuarioId);

    @Query("select c from Categoria c where c.usuario.id = :usuarioId and c.tipo = :tipo order by c.nombre")
    List<Categoria> buscarPorUsuarioYTipo(@Param("usuarioId") Long usuarioId,
                                          @Param("tipo") TipoCategoria tipo);

    @Query("select c from Categoria c where c.id = :id and c.usuario.id = :usuarioId")
    Optional<Categoria> buscarPorIdYUsuario(@Param("id") Long id, @Param("usuarioId") Long usuarioId);
}