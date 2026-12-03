package bosch.finanzas.transaccion;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransaccionRepository extends JpaRepository<Transaccion, Long> {

    @Query("""
            select t from Transaccion t
            join fetch t.cuenta
            join fetch t.categoria
            where t.cuenta.id = :cuentaId
            order by t.fecha desc, t.id desc
            """)
    List<Transaccion> buscarPorCuenta(@Param("cuentaId") Long cuentaId);

    @Query("""
            select t from Transaccion t
            join fetch t.cuenta
            join fetch t.categoria
            where t.id = :id and t.cuenta.id = :cuentaId
            """)
    Optional<Transaccion> buscarPorIdYCuenta(@Param("id") Long id, @Param("cuentaId") Long cuentaId);
}