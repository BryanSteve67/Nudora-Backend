package bosch.finanzas.auth;

import java.time.Instant;

public record LoginResponse(String token, String tipo, Instant caducaEn) {
}