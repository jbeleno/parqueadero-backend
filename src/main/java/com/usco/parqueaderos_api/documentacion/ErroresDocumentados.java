package com.usco.parqueaderos_api.documentacion;

import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Los errores que puede dar cada tipo de petición, con el cuerpo que llega de verdad. */
enum ErroresDocumentados {

    PETICION("400", "Falta un dato o no vale", "Error de validacion", "ERR_VALIDATION"),
    SESION("401", "Las credenciales no valen", "Correo o contraseña incorrectos", "ERR_BAD_CREDENTIALS"),
    PERMISO("403", "Sin permiso. Si falta el token o venció, llega sin cuerpo",
            "No tienes permiso para realizar esta accion", "ERR_FORBIDDEN"),
    AUSENTE("404", "No existe", "Ticket no encontrado con id: 7", "ERR_NOT_FOUND"),
    CONFLICTO("409", "Choca con algo que ya existe o está en curso",
            "El vehiculo ya tiene un ticket EN_CURSO en este parqueadero", "ERR_TICKET_DUPLICADO"),
    REGLA("422", "La petición está bien escrita, pero una regla del negocio no la permite",
            "La tarifa no es de este parqueadero", "ERR_TARIFA_OTRO_PARQUEADERO"),
    DEMASIADAS("429", "Demasiadas peticiones desde esa dirección. Retry-After dice cuántos segundos esperar",
            "Demasiados intentos seguidos. Espera un minuto.", "ERR_TOO_MANY_REQUESTS");

    private final String estado;
    private final ApiResponse respuesta;

    ErroresDocumentados(String estado, String descripcion, String mensaje, String codigo) {
        this.estado = estado;
        Map<String, Object> ejemplo = new LinkedHashMap<>();
        ejemplo.put("success", false);
        ejemplo.put("message", mensaje);
        ejemplo.put("errorCode", codigo);
        if (codigo.equals("ERR_VALIDATION")) ejemplo.put("errors", Map.of("vehiculoId", "El vehículo es obligatorio"));
        ejemplo.put("timestamp", "2026-01-15T10:30:00");
        ObjectSchema forma = new ObjectSchema();
        ejemplo.keySet().forEach(campo -> forma.addProperty(campo, new StringSchema()));
        this.respuesta = new ApiResponse().description(descripcion).content(new Content().addMediaType("application/json",
                new MediaType().schema(forma).example(ejemplo)));
    }

    static Map<String, ApiResponse> todos() {
        return Stream.of(values()).collect(Collectors.toMap(Enum::name, error -> error.respuesta));
    }

    static void anadir(Operation operacion, boolean publica, boolean conId, boolean cambia, boolean limitada) {
        boolean conDatos = operacion.getParameters() != null || operacion.getRequestBody() != null;
        if (conDatos) PETICION.en(operacion);
        if (publica && cambia) SESION.en(operacion);
        if (!publica) PERMISO.en(operacion);
        if (conId) AUSENTE.en(operacion);
        if (cambia) {
            CONFLICTO.en(operacion);
            REGLA.en(operacion);
        }
        if (limitada) DEMASIADAS.en(operacion);
    }

    private void en(Operation operacion) {
        operacion.getResponses().addApiResponse(estado, new ApiResponse().$ref("#/components/responses/" + name()));
    }
}
