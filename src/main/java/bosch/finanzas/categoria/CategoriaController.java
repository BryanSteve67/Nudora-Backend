package bosch.finanzas.categoria;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import bosch.finanzas.seguridad.UsuarioActual;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/categorias")
public class CategoriaController {

    private final CategoriaService categoriaService;

    public CategoriaController(CategoriaService categoriaService) {
        this.categoriaService = categoriaService;
    }

    @GetMapping
    public List<CategoriaResponse> listar(Authentication autenticacion,
                                          @RequestParam(required = false) TipoCategoria tipo) {
        return categoriaService.listar(UsuarioActual.id(autenticacion), tipo).stream()
                .map(CategoriaResponse::desde).toList();
    }

    @GetMapping("/{categoriaId}")
    public CategoriaResponse obtener(Authentication autenticacion, @PathVariable Long categoriaId) {
        return CategoriaResponse.desde(
                categoriaService.obtener(UsuarioActual.id(autenticacion), categoriaId));
    }

    @PostMapping
    public ResponseEntity<CategoriaResponse> crear(Authentication autenticacion,
                                                   @Valid @RequestBody CrearCategoriaRequest peticion) {
        Categoria nueva = categoriaService.crear(
                UsuarioActual.id(autenticacion), peticion.nombre(), peticion.tipo());
        return ResponseEntity.status(HttpStatus.CREATED).body(CategoriaResponse.desde(nueva));
    }

    @PutMapping("/{categoriaId}")
    public CategoriaResponse renombrar(Authentication autenticacion, @PathVariable Long categoriaId,
                                       @Valid @RequestBody RenombrarCategoriaRequest peticion) {
        return CategoriaResponse.desde(categoriaService.renombrar(
                UsuarioActual.id(autenticacion), categoriaId, peticion.nombre()));
    }

    @DeleteMapping("/{categoriaId}")
    public ResponseEntity<Void> eliminar(Authentication autenticacion, @PathVariable Long categoriaId) {
        categoriaService.eliminar(UsuarioActual.id(autenticacion), categoriaId);
        return ResponseEntity.noContent().build();
    }
}