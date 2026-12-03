package bosch.finanzas.transaccion;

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
import org.springframework.web.bind.annotation.RestController;

import bosch.finanzas.seguridad.UsuarioActual;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/cuentas/{cuentaId}/transacciones")
public class TransaccionController {

    private final TransaccionService transaccionService;

    public TransaccionController(TransaccionService transaccionService) {
        this.transaccionService = transaccionService;
    }

    @GetMapping
    public List<TransaccionResponse> listar(Authentication autenticacion, @PathVariable Long cuentaId) {
        return transaccionService.listar(UsuarioActual.id(autenticacion), cuentaId).stream()
                .map(TransaccionResponse::desde).toList();
    }

    @GetMapping("/{transaccionId}")
    public TransaccionResponse obtener(Authentication autenticacion, @PathVariable Long cuentaId,
                                       @PathVariable Long transaccionId) {
        return TransaccionResponse.desde(
                transaccionService.obtener(UsuarioActual.id(autenticacion), cuentaId, transaccionId));
    }

    @PostMapping
    public ResponseEntity<TransaccionResponse> crear(Authentication autenticacion,
                                                     @PathVariable Long cuentaId,
                                                     @Valid @RequestBody TransaccionRequest p) {
        Transaccion nueva = transaccionService.crear(UsuarioActual.id(autenticacion), cuentaId,
                p.categoriaId(), p.importe(), p.fecha(), p.descripcion());
        return ResponseEntity.status(HttpStatus.CREATED).body(TransaccionResponse.desde(nueva));
    }

    @PutMapping("/{transaccionId}")
    public TransaccionResponse actualizar(Authentication autenticacion, @PathVariable Long cuentaId,
                                          @PathVariable Long transaccionId,
                                          @Valid @RequestBody TransaccionRequest p) {
        return TransaccionResponse.desde(transaccionService.actualizar(
                UsuarioActual.id(autenticacion), cuentaId, transaccionId,
                p.categoriaId(), p.importe(), p.fecha(), p.descripcion()));
    }

    @DeleteMapping("/{transaccionId}")
    public ResponseEntity<Void> eliminar(Authentication autenticacion, @PathVariable Long cuentaId,
                                         @PathVariable Long transaccionId) {
        transaccionService.eliminar(UsuarioActual.id(autenticacion), cuentaId, transaccionId);
        return ResponseEntity.noContent().build();
    }
}