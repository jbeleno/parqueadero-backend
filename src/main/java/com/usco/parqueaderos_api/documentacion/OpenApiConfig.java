package com.usco.parqueaderos_api.documentacion;

import com.usco.parqueaderos_api.audit.aspect.MotivoObligatorioInterceptor;
import com.usco.parqueaderos_api.audit.context.AuditContextFilter;
import com.usco.parqueaderos_api.common.web.LimitePorIpFilter;
import com.usco.parqueaderos_api.idempotencia.IdempotenciaFilter;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.HeaderParameter;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Set;

/** Lo que vale para toda la API y no se ve en cada controlador: la sesión, las cabeceras y los errores. */
@Configuration
class OpenApiConfig {

    private static final String SESION = "sesion";
    private static final Set<PathItem.HttpMethod> CAMBIOS = Set.of(PathItem.HttpMethod.POST, PathItem.HttpMethod.PUT,
            PathItem.HttpMethod.PATCH, PathItem.HttpMethod.DELETE);

    private static final String PRESENTACION = """
            Gestión de parqueaderos de varias empresas.

            **Sesión.** `POST /api/auth/login` devuelve un `accessToken`; va en `Authorization: Bearer …`. Sin él, o con uno \
            vencido, la respuesta es un 403 sin cuerpo.

            **Respuestas.** Todas llevan `success`, `message`, `data` y `timestamp`. En un error, `errorCode` es estable y \
            es lo que conviene mirar desde el código; `message` es para las personas.

            **Listados.** Llegan enteros si no se pide página. Con `page` y `size` llega ese trozo, y `X-Total-Count` dice \
            cuántas filas hay.

            **Seguimiento.** Cada respuesta trae `X-Request-Id`: con ese id se encuentra la petición en el log y en la \
            auditoría. Se puede mandar uno propio.""";

    @Bean
    OpenAPI api(@Value("${app.version}") String version) {
        return new OpenAPI()
                .info(new Info().title("API de parqueaderos").version(version).description(PRESENTACION))
                .components(new Components().addSecuritySchemes(SESION,
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")));
    }

    @Bean
    OpenApiCustomizer loQueEsComun() {
        return api -> {
            api.getComponents().setResponses(ErroresDocumentados.todos());
            api.getPaths().forEach((ruta, metodos) -> metodos.readOperationsMap()
                    .forEach((metodo, operacion) -> completar(ruta, metodo, operacion)));
        };
    }

    private static void completar(String ruta, PathItem.HttpMethod metodo, Operation operacion) {
        boolean publica = LimitePorIpFilter.RUTAS.contains(ruta) || ruta.equals("/api/auth/refresh") || ruta.equals("/api/health");
        if (!publica) operacion.setSecurity(List.of(new SecurityRequirement().addList(SESION)));
        if (MotivoObligatorioInterceptor.exige(metodo.name(), ruta)) operacion.addParametersItem(cabecera(
                AuditContextFilter.HEADER_MOTIVO, "Por qué se hace, en diez caracteres o más. Queda en la auditoría",
                "Corrige la entrada de las 8:15").required(true));
        if (!publica && IdempotenciaFilter.METODOS.contains(metodo.name())) operacion.addParametersItem(cabecera(
                IdempotenciaFilter.CLAVE, "Una clave única por intento, para repetir la petición sin que se haga dos veces. "
                        + "Se recuerda un día", "6f1c2a8e-3b0d-4d55-9a57-0c1f2f7f6f11"));
        ErroresDocumentados.anadir(operacion, publica, ruta.contains("{"), CAMBIOS.contains(metodo),
                LimitePorIpFilter.RUTAS.contains(ruta));
    }

    private static Parameter cabecera(String nombre, String descripcion, String ejemplo) {
        return new HeaderParameter().name(nombre).description(descripcion).schema(new StringSchema()).example(ejemplo);
    }
}
