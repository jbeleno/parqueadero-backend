package com.usco.parqueaderos_api.report.service;

import com.usco.parqueaderos_api.auth.acceso.Alcance;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.common.exception.ResourceNotFoundException;
import com.usco.parqueaderos_api.report.entity.ReporteDefinicion;
import com.usco.parqueaderos_api.report.entity.ReporteEjecutado;
import com.usco.parqueaderos_api.report.repository.ReporteDefinicionRepository;
import com.usco.parqueaderos_api.report.repository.ReporteEjecutadoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Reportes cuya consulta vive en {@code reporte_definicion}: solo lectura, con parámetros con nombre, limitados a
 * los parqueaderos de quien los pide y con cada ejecución anotada, también la que falla.
 */
@Service
@RequiredArgsConstructor
public class ReporteParametrizableService {

    private final ReporteDefinicionRepository definiciones;
    private final ReporteEjecutadoRepository ejecuciones;
    private final NamedParameterJdbcTemplate jdbc;
    private final JsonMapper json;
    private final AlcanceSql alcanceSql;
    private final ControlAcceso acceso;

    public List<ReporteDefinicion> disponibles() {
        return definiciones.findDisponiblesPara(acceso.miEmpresaId()).stream().filter(this::permitido).toList();
    }

    public List<ReporteEjecutado> historial() {
        acceso.exigirAdministrador();
        Long empresaId = acceso.miEmpresaId();
        return acceso.alcance() == Alcance.TODO && empresaId == null
                ? ejecuciones.findTop100ByOrderByFechaHoraDesc()
                : ejecuciones.findTop100ByEmpresaIdOrderByFechaHoraDesc(empresaId);
    }

    public Map<String, Object> ejecutar(String clave, Map<String, Object> parametros) {
        ReporteDefinicion definicion = definiciones.findByClaveConFallbackGlobal(clave, acceso.miEmpresaId())
                .stream().findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("ReporteDefinicion no encontrado: " + clave));
        if (!permitido(definicion)) {
            throw new AccessDeniedException("No tienes rol con acceso a este reporte: " + clave);
        }
        String consulta = definicion.getSqlTemplate().trim();
        if (!consulta.toLowerCase().startsWith("select")) {
            throw new BusinessException("El reporte solo puede contener SELECT", "ERR_REPORT_UNSAFE");
        }
        Map<String, Object> valores = porDefecto(definicion);
        parametros.forEach((nombre, valor) -> valores.put(nombre, conFecha(nombre, valor)));
        String limitada = alcanceSql.limitar(consulta, valores);

        ReporteEjecutado ejecucion = anotacion(definicion, clave, parametros);
        long inicio = System.currentTimeMillis();
        List<Map<String, Object>> filas;
        try {
            filas = jdbc.queryForList(limitada, valores);
        } catch (RuntimeException e) {
            ejecucion.setEstado("ERROR");
            ejecucion.setErrorMensaje(e.getMessage());
            ejecucion.setDuracionMs(System.currentTimeMillis() - inicio);
            ejecuciones.save(ejecucion);
            throw new BusinessException("Error ejecutando reporte: " + e.getMessage(), "ERR_REPORT_FAIL");
        }
        boolean truncado = filas.size() > definicion.getMaxFilas();
        if (truncado) filas = filas.subList(0, definicion.getMaxFilas());
        ejecucion.setFilasDevueltas(filas.size());
        ejecucion.setDuracionMs(System.currentTimeMillis() - inicio);
        ejecuciones.save(ejecucion);
        return Map.of("clave", clave, "nombre", definicion.getNombre(), "filas", filas,
                "totalFilas", filas.size(), "truncado", truncado, "duracionMs", ejecucion.getDuracionMs());
    }

    /** Los valores que la definición trae para lo que no se mande. */
    private Map<String, Object> porDefecto(ReporteDefinicion definicion) {
        Map<String, Object> valores = new HashMap<>();
        if (definicion.getFiltrosJson() == null) return valores;
        for (JsonNode filtro : json.readTree(definicion.getFiltrosJson())) {
            if (filtro.has("default")) {
                valores.put(filtro.path("clave").asString(), json.convertValue(filtro.get("default"), Object.class));
            }
        }
        return valores;
    }

    private boolean permitido(ReporteDefinicion definicion) {
        String roles = definicion.getRolesPermitidos();
        return roles == null || roles.isBlank()
                || Arrays.stream(roles.split(",")).map(String::trim).anyMatch(acceso::tengoRol);
    }

    private ReporteEjecutado anotacion(ReporteDefinicion definicion, String clave, Map<String, Object> parametros) {
        ReporteEjecutado ejecucion = new ReporteEjecutado();
        ejecucion.setReporteDefinicionId(definicion.getId());
        ejecucion.setClaveReporte(clave);
        ejecucion.setEmpresaId(acceso.miEmpresaId());
        ejecucion.setParametrosJson(parametros.toString());
        ejecucion.setEjecutadoPorUsuarioId(acceso.miUsuarioId());
        ejecucion.setFechaHora(LocalDateTime.now());
        return ejecucion;
    }

    /**
     * PostgreSQL no compara un texto con una columna de fecha: lo que parezca una fecha se manda como fecha.
     * Un {@code hasta} sin hora incluye ese día entero.
     */
    private static Object conFecha(String nombre, Object valor) {
        if (!(valor instanceof String texto)) return valor;
        try {
            if (texto.length() != 10) return LocalDateTime.parse(texto);
            LocalDate dia = LocalDate.parse(texto);
            return nombre.equals("hasta") ? dia.plusDays(1).atStartOfDay().minus(1, ChronoUnit.MICROS) : dia;
        } catch (DateTimeParseException noEsFecha) {
            return texto;
        }
    }
}
