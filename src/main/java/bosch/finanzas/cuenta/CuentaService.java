package bosch.finanzas.cuenta;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import bosch.finanzas.categoria.TipoCategoria;
import bosch.finanzas.error.ConflictoException;
import bosch.finanzas.error.RecursoNoEncontradoException;
import bosch.finanzas.usuario.Usuario;
import bosch.finanzas.usuario.UsuarioRepository;

@Service
public class CuentaService {

    private final CuentaRepository cuentaRepository;
    private final UsuarioRepository usuarioRepository;

    public CuentaService(CuentaRepository cuentaRepository, UsuarioRepository usuarioRepository) {
        this.cuentaRepository = cuentaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public List<CuentaConSaldo> listar(Long usuarioId) {
        return cuentaRepository.buscarPorUsuario(usuarioId).stream()
                .map(this::conSaldo)
                .toList();
    }

    @Transactional(readOnly = true)
    public CuentaConSaldo obtener(Long usuarioId, Long cuentaId) {
        return conSaldo(buscar(usuarioId, cuentaId));
    }

    @Transactional
    public CuentaConSaldo crear(Long usuarioId, String nombre, BigDecimal saldoInicial) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado: " + usuarioId));
        BigDecimal saldo = (saldoInicial != null) ? saldoInicial : BigDecimal.ZERO;
        try {
            Cuenta nueva = cuentaRepository.saveAndFlush(new Cuenta(usuario, nombre, saldo));
            return conSaldo(nueva);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictoException("Ya existe una cuenta llamada '" + nombre.trim() + "'");
        }
    }

    @Transactional
    public CuentaConSaldo actualizar(Long usuarioId, Long cuentaId, String nombre, BigDecimal saldoInicial) {
        Cuenta cuenta = buscar(usuarioId, cuentaId);
        cuenta.actualizar(nombre, saldoInicial);
        try {
            cuentaRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ConflictoException("Ya existe una cuenta llamada '" + nombre.trim() + "'");
        }
        return conSaldo(cuenta);
    }

    @Transactional
    public void eliminar(Long usuarioId, Long cuentaId, boolean confirmado) {
        Cuenta cuenta = buscar(usuarioId, cuentaId);
        long transacciones = cuentaRepository.contarTransacciones(cuentaId);
        if (transacciones > 0 && !confirmado) {
            throw new ConflictoException("La cuenta '" + cuenta.getNombre() + "' tiene " + transacciones
                    + " transacción(es) que se borrarán con ella. "
                    + "Repite la petición con confirmar=true para eliminarla");
        }
        cuentaRepository.delete(cuenta);
    }

    private Cuenta buscar(Long usuarioId, Long cuentaId) {
        return cuentaRepository.buscarPorIdYUsuario(cuentaId, usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cuenta no encontrada: " + cuentaId));
    }

    private CuentaConSaldo conSaldo(Cuenta cuenta) {
        BigDecimal ingresos = cuentaRepository
                .sumarImportes(cuenta.getId(), TipoCategoria.INGRESO).orElse(BigDecimal.ZERO);
        BigDecimal gastos = cuentaRepository
                .sumarImportes(cuenta.getId(), TipoCategoria.GASTO).orElse(BigDecimal.ZERO);
        return new CuentaConSaldo(cuenta, cuenta.getSaldoInicial().add(ingresos).subtract(gastos));
    }
}