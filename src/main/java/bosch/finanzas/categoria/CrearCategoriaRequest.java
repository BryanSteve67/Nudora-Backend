package bosch.finanzas.categoria;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CrearCategoriaRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 60, message = "El nombre admite como máximo 60 caracteres")
        String nombre,

        @NotNull(message = "El tipo es obligatorio")
        TipoCategoria tipo) {
}