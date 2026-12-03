package bosch.finanzas.integracion;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;

import com.jayway.jsonpath.JsonPath;

/** Llama a la API real que arranca la prueba, igual que haría Postman. */
final class ClienteApi {

    private final HttpClient http = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .build();
    private final String base;

    ClienteApi(int puerto) {
        this.base = "http://localhost:" + puerto;
    }

    Respuesta get(String ruta, String token) {
        return enviar("GET", ruta, null, token);
    }

    Respuesta post(String ruta, String json, String token) {
        return enviar("POST", ruta, json, token);
    }

    Respuesta put(String ruta, String json, String token) {
        return enviar("PUT", ruta, json, token);
    }

    Respuesta delete(String ruta, String token) {
        return enviar("DELETE", ruta, null, token);
    }

    private Respuesta enviar(String metodo, String ruta, String json, String token) {
        HttpRequest.Builder peticion = HttpRequest.newBuilder(URI.create(base + ruta));
        if (token != null) {
            peticion.header("Authorization", "Bearer " + token);
        }
        if (json != null) {
            peticion.header("Content-Type", "application/json");
            peticion.method(metodo, HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8));
        } else {
            peticion.method(metodo, HttpRequest.BodyPublishers.noBody());
        }
        try {
            HttpResponse<String> r = http.send(peticion.build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return new Respuesta(r.statusCode(), r.body());
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo llamar a " + ruta, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Llamada interrumpida: " + ruta, e);
        }
    }

    /** Código de estado y cuerpo de una respuesta, con atajos para leer el JSON. */
    record Respuesta(int estado, String cuerpo) {

        String texto(String ruta) {
            return JsonPath.read(cuerpo, ruta);
        }

        long numero(String ruta) {
            Number n = JsonPath.read(cuerpo, ruta);
            return n.longValue();
        }

        BigDecimal decimal(String ruta) {
            Object valor = JsonPath.read(cuerpo, ruta);
            return new BigDecimal(valor.toString());
        }

        /** Número de elementos, cuando el cuerpo es una lista JSON. */
        int tamano() {
            List<?> lista = JsonPath.read(cuerpo, "$");
            return lista.size();
        }

        /** Id del elemento de una lista cuyo nombre coincide. */
        long idDe(String nombre) {
            List<Number> ids = JsonPath.read(cuerpo, "$[?(@.nombre=='" + nombre + "')].id");
            return ids.get(0).longValue();
        }
    }
}