package com.usco.parqueaderos_api.report.universal;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Un listado exportable: sus columnas con la expresión SQL de cada una, de dónde salen y cómo se filtran.
 * La clave es la de la URL y el orden de las columnas es el del JSON, el CSV y el PDF.
 */
public record ReporteSpec(String clave, String titulo, Set<String> rolesPermitidos, Map<String, String> columnas,
                          List<String> expresiones, String origen, String porParqueadero, String porEmpresa,
                          String porUsuario, String fecha, String orden) {

    public record Filtros(Long parqueaderoId, Long empresaId, LocalDate desde, LocalDate hasta,
                          Integer limite, Long usuarioFiltro) {}

    public static Definicion reporte(String clave, String titulo, Set<String> roles) {
        return new Definicion(clave, titulo, roles);
    }

    public static final class Definicion {

        private final String clave;
        private final String titulo;
        private final Set<String> roles;
        private final Map<String, String> columnas = new LinkedHashMap<>();
        private final List<String> expresiones = new ArrayList<>();
        private String origen;
        private String porParqueadero;
        private String porEmpresa;
        private String porUsuario;
        private String fecha;

        private Definicion(String clave, String titulo, Set<String> roles) {
            this.clave = clave;
            this.titulo = titulo;
            this.roles = roles;
        }

        public Definicion columna(String nombre, String etiqueta, String expresion) {
            columnas.put(nombre, etiqueta);
            expresiones.add(expresion);
            return this;
        }

        public Definicion origen(String sql) {
            this.origen = sql;
            return this;
        }

        /** La columna que dice a qué parqueadero pertenece la fila. */
        public Definicion parqueadero(String columna) {
            return filtros(columna + " = :parqueaderoId",
                    columna + " IN (SELECT id FROM parqueadero WHERE empresa_id = :empresaId)");
        }

        public Definicion filtros(String porParqueadero, String porEmpresa) {
            this.porParqueadero = porParqueadero;
            this.porEmpresa = porEmpresa;
            return this;
        }

        /** De quién es la fila. El personal de un parqueadero solo ve las suyas. */
        public Definicion usuario(String columna) {
            this.porUsuario = columna + " = :usuarioId";
            return this;
        }

        public Definicion fecha(String columna) {
            this.fecha = columna;
            return this;
        }

        public ReporteSpec orden(String orden) {
            return new ReporteSpec(clave, titulo, roles, columnas, expresiones, origen,
                    porParqueadero, porEmpresa, porUsuario, fecha, orden);
        }
    }
}
