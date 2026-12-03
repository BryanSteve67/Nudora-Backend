package bosch.finanzas.categoria;

import java.util.ArrayList;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import bosch.finanzas.error.ConflictoException;
import bosch.finanzas.error.RecursoNoEncontradoException;
import bosch.finanzas.usuario.Usuario;
import bosch.finanzas.usuario.UsuarioRepository;

@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final UsuarioRepository usuarioRepository;

    public CategoriaService(CategoriaRepository categoriaRepository, UsuarioRepository usuarioRepository) {
        this.categoriaRepository = categoriaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public List<Categoria> listar(Long usuarioId, TipoCategoria tipo) {
        return (tipo == null)
                ? categoriaRepository.buscarPorUsuario(usuarioId)
                : categoriaRepository.buscarPorUsuarioYTipo(usuarioId, tipo);
    }

    @Transactional(readOnly = true)
    public Categoria obtener(Long usuarioId, Long categoriaId) {
        return categoriaRepository.buscarPorIdYUsuario(categoriaId, usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Categoría no encontrada: " + categoriaId));
    }

    @Transactional
    public Categoria crear(Long usuarioId, String nombre, TipoCategoria tipo) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado: " + usuarioId));
        try {
            return categoriaRepository.saveAndFlush(new Categoria(usuario, nombre, tipo));
        } catch (DataIntegrityViolationException e) {
            throw new ConflictoException(
                    "Ya existe una categoría de " + tipo.name().toLowerCase() + " llamada '" + nombre.trim() + "'");
        }
    }

    @Transactional
    public void eliminar(Long usuarioId, Long categoriaId) {
        Categoria categoria = obtener(usuarioId, categoriaId);
        try {
            categoriaRepository.delete(categoria);
            categoriaRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ConflictoException(
                    "No se puede eliminar la categoría '" + categoria.getNombre()
                            + "' porque tiene transacciones asociadas");
        }
    }

    @Transactional
    public Categoria renombrar(Long usuarioId, Long categoriaId, String nombre) {
        Categoria categoria = obtener(usuarioId, categoriaId);
        categoria.renombrar(nombre);
        try {
            categoriaRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ConflictoException(
                    "Ya existe una categoría de " + categoria.getTipo().name().toLowerCase()
                            + " llamada '" + nombre.trim() + "'");
        }
        return categoria;
    }

    private static final List<String> GASTOS_INICIALES = List.of(
            "Alimentación", "Vivienda", "Salud", "Transporte", "Educación", "Vestimenta", "Suscripciones", "Ocio", "Otros");
    private static final List<String> INGRESOS_INICIALES = List.of(
            "Nómina", "Trabajo autónomo", "Inversiones", "Otros");

    @Transactional
    public void crearIniciales(Usuario usuario) {
        List<Categoria> categorias = new ArrayList<>();
        GASTOS_INICIALES.forEach(n -> categorias.add(new Categoria(usuario, n, TipoCategoria.GASTO)));
        INGRESOS_INICIALES.forEach(n -> categorias.add(new Categoria(usuario, n, TipoCategoria.INGRESO)));
        categoriaRepository.saveAll(categorias);
    }
}