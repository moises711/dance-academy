package academia.ui.service;

import academia.ui.model.Models.ResultadoDni;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Servicio para consultar datos de personas por DNI usando la API de Scrall (Reniec).
 * Utiliza java.net.http.HttpClient nativo de Java 11+ sin dependencias externas.
 */
public class ScrallDniService {

    private static final String API_URL = "https://api.scrall.net/v1/reniec/basico";
    /** Fichero de configuracion, al lado de la base de datos y fuera de git. */
    private static final java.nio.file.Path CONFIGURACION =
            java.nio.file.Path.of("data", "configuracion.properties");

    private final String token;
    private final HttpClient httpClient;

    private static final Pattern PATTERN_NOMBRES = campoJson("preNombres");
    private static final Pattern PATTERN_PATERNO = campoJson("apePaterno");
    private static final Pattern PATTERN_MATERNO = campoJson("apeMaterno");
    private static final Pattern PATTERN_MENSAJE = campoJson("message");
    private static final Pattern PATTERN_NOMBRES_LEGACY = campoJson("D_PRENOMBRES");
    private static final Pattern PATTERN_PATERNO_LEGACY = campoJson("D_APEPATERNO");
    private static final Pattern PATTERN_MATERNO_LEGACY = campoJson("D_APEMATERNO");

    public ScrallDniService() {
        this(tokenConfigurado());
    }

    /** La clave se lee de fuera del codigo: propiedad del sistema, variable de
     *  entorno o data/configuracion.properties, en ese orden. Escrita en el
     *  fuente acababa en cualquier copia del proyecto que se subiera. */
    static String tokenConfigurado() {
        String desdeProperty = System.getProperty("newdance.dni.token");
        if (desdeProperty != null && !desdeProperty.isBlank()) return desdeProperty.trim();
        String desdeEntorno = System.getenv("NEWDANCE_DNI_TOKEN");
        if (desdeEntorno != null && !desdeEntorno.isBlank()) return desdeEntorno.trim();
        try (var entrada = java.nio.file.Files.newInputStream(CONFIGURACION)) {
            var propiedades = new java.util.Properties();
            propiedades.load(entrada);
            String valor = propiedades.getProperty("dni.token", "");
            return valor.isBlank() ? null : valor.trim();
        } catch (Exception sinFichero) {
            return null;
        }
    }

    public ScrallDniService(String token) {
        this.token = token != null && !token.isBlank() ? token.trim() : null;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(6))
                .build();
    }

    /**
     * Consulta el DNI en la API de Scrall.
     * Retorna ResultadoDni con los datos obtenidos o null si no se encontró o hubo error.
     */
    public ResultadoDni consultar(String dni) {
        if (dni == null || !dni.matches("\\d{8}")) {
            return null;
        }
        if (token == null) {
            throw new IllegalStateException("No está configurada la clave API de DNI.");
        }

        try {
            HttpResponse<String> response = enviarConsulta(dni, "Basic " + token);
            // Compatibilidad con la autenticación Bearer usada por la versión anterior.
            if (response.statusCode() == 401) {
                response = enviarConsulta(dni, "Bearer " + token);
            }

            if (response.statusCode() == 200) {
                String body = response.body();
                if (body != null && "found data".equals(extraerCampo(PATTERN_MENSAJE, body))) {
                    String nombres = extraerCampo(body, PATTERN_NOMBRES, PATTERN_NOMBRES_LEGACY);
                    String apePat = extraerCampo(body, PATTERN_PATERNO, PATTERN_PATERNO_LEGACY);
                    String apeMat = extraerCampo(body, PATTERN_MATERNO, PATTERN_MATERNO_LEGACY);

                    String apellidos = (apePat + " " + apeMat).trim();
                    if (!nombres.isEmpty() || !apellidos.isEmpty()) {
                        return new ResultadoDni(dni, nombres, apellidos);
                    }
                }
            } else {
                System.err.println("[ScrallDniService] La API respondió HTTP " + response.statusCode() + ".");
                if (response.statusCode() == 401 || response.statusCode() == 403) {
                    throw new IllegalStateException("Scrall rechazó la clave API (HTTP " + response.statusCode()
                            + "). Revisa que siga activa y tenga acceso a RENIEC Básico.");
                }
                throw new IllegalStateException("Scrall respondió HTTP " + response.statusCode() + ".");
            }
        } catch (Exception ex) {
            System.err.println("[ScrallDniService] No se pudo completar la consulta: " + ex.getMessage());
            if (ex instanceof IllegalStateException estado) throw estado;
            throw new IllegalStateException("No se pudo conectar con Scrall. Verifica tu conexión e inténtalo otra vez.");
        }

        return null;
    }

    private static String extraerCampo(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return "";
    }

    private HttpResponse<String> enviarConsulta(String dni, String autorizacion) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(API_URL))
                .timeout(Duration.ofSeconds(8))
                .header("Authorization", autorizacion)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{\"dni\":\"" + dni + "\"}"))
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static String extraerCampo(String text, Pattern actual, Pattern anterior) {
        String valor = extraerCampo(actual, text);
        return valor.isEmpty() ? extraerCampo(anterior, text) : valor;
    }

    private static Pattern campoJson(String nombre) {
        return Pattern.compile("\"" + Pattern.quote(nombre) + "\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"");
    }
}
