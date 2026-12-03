package bosch.finanzas.cuenta;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import bosch.finanzas.categoria.TipoCategoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CuentaRepository extends JpaRepository<Cuenta, Long> {

    @Query("select c from Cuenta c where c.usuario.id = :usuarioId order by c.nombre")
    List<Cuenta> buscarPorUsuario(@Param("usuarioId") Long usuarioId);

    @Query("select c from Cuenta c where c.id = :id and c.usuario.id = :usuarioId")
    Optional<Cuenta> buscarPorIdYUsuario(@Param("id") Long id, @Param("usuarioId") Long usuarioId);

    @Query("""
        select sum(t.importe) from Transaccion t
        where t.cuenta.id = :cuentaId and t.categoria.tipo = :tipo
        """)
    Optional<BigDecimal> sumarImportes(@Param("cuentaId") Long cuentaId,
                                       @Param("tipo") TipoCategoria tipo);

    @Query("select count(t) from Transaccion t where t.cuenta.id = :cuentaId")
    long contarTransacciones(@Param("cuentaId") Long cuentaId);
}