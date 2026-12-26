package com.usco.parqueaderos_api.report.universal;

import com.usco.parqueaderos_api.report.universal.ReporteSpec.Filtros;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Ejecuta un {@link ReporteSpec} con solo los filtros que vienen. */
@Component
@RequiredArgsConstructor
public class ConsultaReporte {

    private static final int MAXIMO_FILAS = 5000;

    private final EntityManager em;

    /** @param hayMas el reporte se cortó en el límite */
    public record Resultado(List<Map<String, Object>> filas, boolean hayMas) {}

    public Resultado ejecutar(ReporteSpec reporte, Filtros filtros) {
        Map<String, Object> parametros = new HashMap<>();
        List<String> condiciones = new ArrayList<>();
        filtrar(condiciones, parametros, reporte.porParqueadero(), "parqueaderoId", filtros.parqueaderoId());
        filtrar(condiciones, parametros, reporte.porEmpresa(), "empresaId", filtros.empresaId());
        filtrar(condiciones, parametros, reporte.porUsuario(), "usuarioId", filtros.usuarioFiltro());
        if (reporte.fecha() != null) {
            filtrar(condiciones, parametros, reporte.fecha() + " >= :desde", "desde",
                    filtros.desde() == null ? null : filtros.desde().atStartOfDay());
            filtrar(condiciones, parametros, reporte.fecha() + " < :hasta", "hasta",
                    filtros.hasta() == null ? null : filtros.hasta().plusDays(1).atStartOfDay());
        }
        Query consulta = em.createNativeQuery("SELECT " + String.join(", ", reporte.expresiones())
                + " FROM " + reporte.origen()
                + (condiciones.isEmpty() ? "" : " WHERE " + String.join(" AND ", condiciones))
                + " ORDER BY " + reporte.orden());
        parametros.forEach(consulta::setParameter);
        int limite = filtros.limite() == null ? MAXIMO_FILAS : Math.clamp(filtros.limite(), 1, MAXIMO_FILAS);
        consulta.setMaxResults(limite + 1);
        @SuppressWarnings("unchecked")
        List<Object[]> filas = consulta.getResultList();
        List<String> columnas = List.copyOf(reporte.columnas().keySet());
        return new Resultado(filas.stream().limit(limite).map(fila -> conNombres(columnas, fila)).toList(), filas.size() > limite);
    }

    private static void filtrar(List<String> condiciones, Map<String, Object> parametros,
                                String condicion, String nombre, Object valor) {
        if (condicion == null || valor == null) return;
        condiciones.add(condicion);
        parametros.put(nombre, valor);
    }

    private static Map<String, Object> conNombres(List<String> columnas, Object[] fila) {
        Map<String, Object> salida = new LinkedHashMap<>();
        for (int i = 0; i < columnas.size(); i++) salida.put(columnas.get(i), legible(fila[i]));
        return salida;
    }

    private static Object legible(Object valor) {
        return switch (valor) {
            case null -> null;
            case Timestamp momento -> momento.toLocalDateTime().toString();
            case LocalDateTime momento -> momento.toString();
            case Date dia -> dia.toLocalDate().toString();
            default -> valor;
        };
    }
}
