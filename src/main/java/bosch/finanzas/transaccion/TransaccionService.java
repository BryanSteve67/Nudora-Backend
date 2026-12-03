package bosch.finanzas.transaccion;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import bosch.finanzas.categoria.Categoria;
import bosch.finanzas.categoria.CategoriaRepository;
import bosch.finanzas.cuenta.Cuenta;
import bosch.finanzas.cuenta.CuentaRepository;
import bosch.finanzas.error.RecursoNoEncontradoException;
import bosch.finanzas.error.ValidacionException;

@Service
public class TransaccionService {

    private final TransaccionRepository transaccionRepository;
    private final CuentaRepository cuentaRepository;
    private final CategoriaRepository categoriaRepository;

    public TransaccionService(TransaccionRepository transaccionRepository,
                              CuentaRepository cuentaRepository,
                              CategoriaRepository categoriaRepository) {
        this.transaccionRepository = transaccionRepository;
        this.cuentaRepository = cuentaRepository;
        this.categoriaRepository = categoriaRepository;
    }

    @Transactional(readOnly = true)
    public List<Transaccion> listar(Long usuarioId, Long cuentaId) {
        comprobarCuenta(usuarioId, cuentaId);
        return transaccionRepository.buscarPorCuenta(cuentaId);
    }

    @Transactional(readOnly = true)
    public Transaccion obtener(Long usuarioId, Long cuentaId, Long transaccionId) {
        comprobarCuenta(usuarioId, cuentaId);
        return transaccionRepository.buscarPorIdYCuenta(transaccionId, cuentaId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Transacción no encontrada: " + transaccionId));
    }

    @Transactional
    public Transaccion crear(Long usuarioId, Long cuentaId, Long categoriaId,
                             BigDecimal importe, LocalDate fecha, String descripcion) {
        Cuenta cuenta = comprobarCuenta(usuarioId, cuentaId);
        Categoria categoria = buscarCategoria(usuarioId, categoriaId);
        return transaccionRepository.save(new Transaccion(cuenta, categoria, importe, fecha, descripcion));
    }

    @Transactional
    public Transaccion actualizar(Long usuarioId, Long cuentaId, Long transaccionId,
                                  Long categoriaId, BigDecimal importe, LocalDate fecha,
                                  String descripcion) {
        Transaccion transaccion = obtener(usuarioId, cuentaId, transaccionId);
        Categoria categoria = buscarCategoria(usuarioId, categoriaId);
        transaccion.actualizar(categoria, importe, fecha, descripcion);
        return transaccion;
    }

    @Transactional
    public void eliminar(Long usuarioId, Long cuentaId, Long transaccionId) {
        Transaccion transaccion = obtener(usuarioId, cuentaId, transaccionId);
        transaccionRepository.delete(transaccion);
    }

    private Cuenta comprobarCuenta(Long usuarioId, Long cuentaId) {
        return cuentaRepository.buscarPorIdYUsuario(cuentaId, usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cuenta no encontrada: " + cuentaId));
    }

    private Categoria buscarCategoria(Long usuarioId, Long categoriaId) {
        return categoriaRepository.buscarPorIdYUsuario(categoriaId, usuarioId)
                .orElseThrow(() -> new ValidacionException("categoriaId", "La categoría no existe"));
    }
}