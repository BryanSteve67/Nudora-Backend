package bosch.finanzas.transaccion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import bosch.finanzas.categoria.Categoria;
import bosch.finanzas.categoria.CategoriaRepository;
import bosch.finanzas.categoria.TipoCategoria;
import bosch.finanzas.cuenta.Cuenta;
import bosch.finanzas.cuenta.CuentaRepository;
import bosch.finanzas.error.RecursoNoEncontradoException;
import bosch.finanzas.error.ValidacionException;
import bosch.finanzas.usuario.Usuario;

@ExtendWith(MockitoExtension.class)
class TransaccionServiceTest {

    @Mock
    TransaccionRepository transaccionRepository;
    @Mock
    CuentaRepository cuentaRepository;
    @Mock
    CategoriaRepository categoriaRepository;

    TransaccionService servicio;
    Cuenta cuenta;
    Categoria gasto;

    @BeforeEach
    void preparar() {
        servicio = new TransaccionService(transaccionRepository, cuentaRepository, categoriaRepository);
        Usuario usuario = new Usuario("ana@example.com", "hash", "Ana");
        ReflectionTestUtils.setField(usuario, "id", 1L);
        cuenta = new Cuenta(usuario, "Principal", new BigDecimal("100.00"));
        ReflectionTestUtils.setField(cuenta, "id", 10L);
        gasto = new Categoria(usuario, "Alimentacion", TipoCategoria.GASTO);
        ReflectionTestUtils.setField(gasto, "id", 4L);
    }

    @Test
    void creaLaTransaccionCuandoCuentaYCategoriaSonDelUsuario() {
        when(cuentaRepository.buscarPorIdYUsuario(10L, 1L)).thenReturn(Optional.of(cuenta));
        when(categoriaRepository.buscarPorIdYUsuario(4L, 1L)).thenReturn(Optional.of(gasto));
        when(transaccionRepository.save(any(Transaccion.class))).thenAnswer(i -> i.getArgument(0));

        Transaccion t = servicio.crear(1L, 10L, 4L, new BigDecimal("12.50"),
                LocalDate.of(2026, 11, 8), " Almuerzo ");

        assertThat(t.getCuenta()).isSameAs(cuenta);
        assertThat(t.getCategoria()).isSameAs(gasto);
        assertThat(t.getImporte()).isEqualByComparingTo("12.50");
        assertThat(t.getDescripcion()).isEqualTo("Almuerzo");
    }

    @Test
    void unaCategoriaAjenaSeRechazaYNoSeGuardaNada() {
        when(cuentaRepository.buscarPorIdYUsuario(10L, 1L)).thenReturn(Optional.of(cuenta));
        when(categoriaRepository.buscarPorIdYUsuario(99L, 1L)).thenReturn(Optional.empty());

        ValidacionException ex = assertThrows(ValidacionException.class, () ->
                servicio.crear(1L, 10L, 99L, BigDecimal.TEN, LocalDate.of(2026, 11, 8), null));

        assertThat(ex.getCampo()).isEqualTo("categoriaId");
        verify(transaccionRepository, never()).save(any());
    }

    @Test
    void unaCuentaAjenaSeRechazaAntesDeMirarNadaMas() {
        when(cuentaRepository.buscarPorIdYUsuario(10L, 2L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () ->
                servicio.crear(2L, 10L, 4L, BigDecimal.TEN, LocalDate.of(2026, 11, 8), null));

        verifyNoInteractions(categoriaRepository, transaccionRepository);
    }

    @Test
    void alModificarConUnaCategoriaAjenaLaTransaccionNoCambia() {
        Transaccion existente = new Transaccion(cuenta, gasto, new BigDecimal("10.00"),
                LocalDate.of(2026, 11, 1), "original");
        when(cuentaRepository.buscarPorIdYUsuario(10L, 1L)).thenReturn(Optional.of(cuenta));
        when(transaccionRepository.buscarPorIdYCuenta(7L, 10L)).thenReturn(Optional.of(existente));
        when(categoriaRepository.buscarPorIdYUsuario(99L, 1L)).thenReturn(Optional.empty());

        assertThrows(ValidacionException.class, () -> servicio.actualizar(1L, 10L, 7L, 99L,
                new BigDecimal("50.00"), LocalDate.of(2026, 11, 8), "nueva"));

        assertThat(existente.getImporte()).isEqualByComparingTo("10.00");
        assertThat(existente.getCategoria()).isSameAs(gasto);
        assertThat(existente.getDescripcion()).isEqualTo("original");
    }

    @Test
    void unaTransaccionQueNoEsDeLaCuentaSeTrataComoSiNoExistiera() {
        when(cuentaRepository.buscarPorIdYUsuario(10L, 1L)).thenReturn(Optional.of(cuenta));
        when(transaccionRepository.buscarPorIdYCuenta(7L, 10L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> servicio.obtener(1L, 10L, 7L));
    }
}