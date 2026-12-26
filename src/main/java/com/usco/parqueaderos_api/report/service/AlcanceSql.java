package com.usco.parqueaderos_api.report.service;

import com.usco.parqueaderos_api.auth.acceso.Alcance;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.parking.repository.ParqueaderoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Limita una consulta escrita a mano a los parqueaderos de quien la ejecuta: antepone un {@code WITH} con el
 * nombre de cada tabla del negocio, así que la consulta lee esas filas aunque ella misma no filtre por empresa.
 */
@Component
@RequiredArgsConstructor
class AlcanceSql {

    private static final String PARAMETRO = "parqueaderosVisibles";
    private static final String LIMITE = """
            WITH parqueadero AS (SELECT * FROM public.parqueadero WHERE id IN (:%1$s)),
                 ticket      AS (SELECT * FROM public.ticket      WHERE parqueadero_id IN (:%1$s)),
                 factura     AS (SELECT * FROM public.factura     WHERE parqueadero_id IN (:%1$s)),
                 reserva     AS (SELECT * FROM public.reserva     WHERE parqueadero_id IN (:%1$s)),
                 suscripcion AS (SELECT * FROM public.suscripcion WHERE parqueadero_id IN (:%1$s)),
                 caja        AS (SELECT * FROM public.caja        WHERE parqueadero_id IN (:%1$s)),
                 cierre_dia  AS (SELECT * FROM public.cierre_dia  WHERE parqueadero_id IN (:%1$s)),
                 convenio    AS (SELECT * FROM public.convenio    WHERE parqueadero_id IN (:%1$s)),
                 pago        AS (SELECT * FROM public.pago        WHERE factura_id IN (SELECT id FROM factura)),
                 resolucion_dian AS (SELECT * FROM public.resolucion_dian WHERE parqueadero_id IN (:%1$s)),
                 punto_parqueo   AS (SELECT * FROM public.punto_parqueo WHERE sub_seccion_id IN (
                     SELECT ss.id FROM public.sub_seccion ss JOIN public.seccion s ON s.id = ss.seccion_id
                      WHERE s.parqueadero_id IN (:%1$s))),
                 vehiculo        AS (SELECT * FROM public.vehiculo WHERE id IN (
                     SELECT vehiculo_id FROM public.ticket WHERE parqueadero_id IN (:%1$s)
                      UNION SELECT vehiculo_id FROM public.reserva WHERE parqueadero_id IN (:%1$s)
                      UNION SELECT vehiculo_id FROM public.suscripcion WHERE parqueadero_id IN (:%1$s)))
            """.formatted(PARAMETRO);
    private static final Long NINGUNO = -1L;

    private final ControlAcceso acceso;
    private final ParqueaderoRepository parqueaderos;

    /** @param parametros recibe además la lista de parqueaderos visibles */
    String limitar(String consulta, Map<String, Object> parametros) {
        if (acceso.alcance() == Alcance.TODO) return consulta;
        List<Long> visibles = acceso.alcance() == Alcance.EMPRESA
                ? parqueaderos.findIdsByEmpresaId(acceso.miEmpresaId())
                : acceso.misParqueaderos();
        Object pedido = parametros.get("parqueaderoId");
        if (pedido != null && visibles.stream().noneMatch(id -> id.toString().equals(pedido.toString()))) {
            throw new AccessDeniedException("Parqueadero fuera de tu alcance");
        }
        parametros.put(PARAMETRO, visibles.isEmpty() ? List.of(NINGUNO) : visibles);
        return LIMITE + consulta;
    }
}
