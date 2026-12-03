package bosch.finanzas.cuenta;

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
@RequestMapping("/api/cuentas")
public class CuentaController {

    private final CuentaService cuentaService;

    public CuentaController(CuentaService cuentaService) {
        this.cuentaService = cuentaService;
    }

    @GetMapping
    public List<CuentaResponse> listar(Authentication autenticacion) {
        return cuentaService.listar(UsuarioActual.id(autenticacion)).stream()
                .map(CuentaResponse::desde).toList();
    }

    @GetMapping("/{cuentaId}")
    public CuentaResponse obtener(Authentication autenticacion, @PathVariable Long cuentaId) {
        return CuentaResponse.desde(cuentaService.obtener(UsuarioActual.id(autenticacion), cuentaId));
    }

    @PostMapping
    public ResponseEntity<CuentaResponse> crear(Authentication autenticacion,
                                                @Valid @RequestBody CrearCuentaRequest peticion) {
        CuentaConSaldo nueva = cuentaService.crear(
                UsuarioActual.id(autenticacion), peticion.nombre(), peticion.saldoInicial());
        return ResponseEntity.status(HttpStatus.CREATED).body(CuentaResponse.desde(nueva));
    }

    @PutMapping("/{cuentaId}")
    public CuentaResponse actualizar(Authentication autenticacion, @PathVariable Long cuentaId,
                                     @Valid @RequestBody ActualizarCuentaRequest peticion) {
        return CuentaResponse.desde(cuentaService.actualizar(
                UsuarioActual.id(autenticacion), cuentaId, peticion.nombre(), peticion.saldoInicial()));
    }

    @DeleteMapping("/{cuentaId}")
    public ResponseEntity<Void> eliminar(Authentication autenticacion, @PathVariable Long cuentaId,
                                         @RequestParam(defaultValue = "false") boolean confirmar) {
        cuentaService.eliminar(UsuarioActual.id(autenticacion), cuentaId, confirmar);
        return ResponseEntity.noContent().build();
    }
}