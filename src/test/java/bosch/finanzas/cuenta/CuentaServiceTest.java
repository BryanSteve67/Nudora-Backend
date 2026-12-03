package bosch.finanzas.cuenta;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import bosch.finanzas.categoria.TipoCategoria;
import bosch.finanzas.error.ConflictoException;
import bosch.finanzas.error.RecursoNoEncontradoException;
import bosch.finanzas.usuario.Usuario;
import bosch.finanzas.usuario.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class CuentaServiceTest {

    @Mock
    CuentaRepository cuentaRepository;
    @Mock
    UsuarioRepository usuarioRepository;

    CuentaService servicio;
    Usuario usuario;

    @BeforeEach
    void preparar() {
        servicio = new CuentaService(cuentaRepository, usuarioRepository);
        usuario = new Usuario("ana@example.com", "hash", "Ana");
        ReflectionTestUtils.setField(usuario, "id", 1L);
    }

    private Cuenta cuenta(long id, String saldoInicial) {
        Cuenta c = new Cuenta(usuario, "Principal", new BigDecimal(saldoInicial));
        ReflectionTestUtils.setField(c, "id", id);
        return c;
    }

    @Test
    void elSaldoEsSaldoInicialMasIngresosMenosGastos() {
        when(cuentaRepository.buscarPorIdYUsuario(5L, 1L)).thenReturn(Optional.of(cuenta(5L, "100.00")));
        when(cuentaRepository.sumarImportes(5L, TipoCategoria.INGRESO))
                .thenReturn(Optional.of(new BigDecimal("250.00")));
        when(cuentaRepository.sumarImportes(5L, TipoCategoria.GASTO))
                .thenReturn(Optional.of(new BigDecimal("30.50")));

        CuentaConSaldo resultado = servicio.obtener(1L, 5L);

        assertThat(resultado.saldo()).isEqualByComparingTo("319.50");
    }

    @Test
    void unaCuentaSinTransaccionesTieneComoSaldoElSaldoInicial() {
        when(cuentaRepository.buscarPorIdYUsuario(5L, 1L)).thenReturn(Optional.of(cuenta(5L, "100.00")));
        when(cuentaRepository.sumarImportes(5L, TipoCategoria.INGRESO)).thenReturn(Optional.empty());
        when(cuentaRepository.sumarImportes(5L, TipoCategoria.GASTO)).thenReturn(Optional.empty());

        assertThat(servicio.obtener(1L, 5L).saldo()).isEqualByComparingTo("100.00");
    }

    @Test
    void elSaldoInicialPuedeSerNegativo() {
        when(cuentaRepository.buscarPorIdYUsuario(5L, 1L)).thenReturn(Optional.of(cuenta(5L, "-50.00")));
        when(cuentaRepository.sumarImportes(5L, TipoCategoria.INGRESO)).thenReturn(Optional.empty());
        when(cuentaRepository.sumarImportes(5L, TipoCategoria.GASTO))
                .thenReturn(Optional.of(new BigDecimal("20.00")));

        assertThat(servicio.obtener(1L, 5L).saldo()).isEqualByComparingTo("-70.00");
    }

    @Test
    void unaCuentaAjenaSeTrataComoSiNoExistiera() {
        when(cuentaRepository.buscarPorIdYUsuario(5L, 2L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> servicio.obtener(2L, 5L));
    }

    @Test
    void noSeBorraUnaCuentaConTransaccionesSinConfirmacion() {
        Cuenta cuenta = cuenta(5L, "100.00");
        when(cuentaRepository.buscarPorIdYUsuario(5L, 1L)).thenReturn(Optional.of(cuenta));
        when(cuentaRepository.contarTransacciones(5L)).thenReturn(3L);

        assertThrows(ConflictoException.class, () -> servicio.eliminar(1L, 5L, false));

        verify(cuentaRepository, never()).delete(any());
    }

    @Test
    void seBorraUnaCuentaConTransaccionesSiSeConfirma() {
        Cuenta cuenta = cuenta(5L, "100.00");
        when(cuentaRepository.buscarPorIdYUsuario(5L, 1L)).thenReturn(Optional.of(cuenta));
        when(cuentaRepository.contarTransacciones(5L)).thenReturn(3L);

        servicio.eliminar(1L, 5L, true);

        verify(cuentaRepository).delete(cuenta);
    }

    @Test
    void unaCuentaSinTransaccionesSeBorraSinConfirmacion() {
        Cuenta cuenta = cuenta(5L, "0.00");
        when(cuentaRepository.buscarPorIdYUsuario(5L, 1L)).thenReturn(Optional.of(cuenta));
        when(cuentaRepository.contarTransacciones(5L)).thenReturn(0L);

        servicio.eliminar(1L, 5L, false);

        verify(cuentaRepository).delete(cuenta);
    }

    @Test
    void unNombreDuplicadoSeConvierteEnConflicto() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(cuentaRepository.saveAndFlush(any(Cuenta.class)))
                .thenThrow(new DataIntegrityViolationException("duplicado"));

        assertThrows(ConflictoException.class, () -> servicio.crear(1L, "Principal", BigDecimal.TEN));
    }

    @Test
    void sinSaldoInicialLaCuentaEmpiezaEnCero() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(cuentaRepository.saveAndFlush(any(Cuenta.class))).thenAnswer(i -> i.getArgument(0));

        CuentaConSaldo resultado = servicio.crear(1L, "Principal", null);

        assertThat(resultado.cuenta().getSaldoInicial()).isEqualByComparingTo("0");
        assertThat(resultado.saldo()).isEqualByComparingTo("0");
    }
}