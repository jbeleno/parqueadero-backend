package com.usco.parqueaderos_api.convenio.service;

import com.usco.parqueaderos_api.audit.aspect.Auditable;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.convenio.dto.ConvenioDTO;
import com.usco.parqueaderos_api.convenio.entity.Convenio;
import com.usco.parqueaderos_api.convenio.repository.ConvenioRepository;
import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import com.usco.parqueaderos_api.parking.repository.ParqueaderoRepository;
import com.usco.parqueaderos_api.user.service.UsuarioNombreResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;

@Service
@RequiredArgsConstructor
public class ConvenioService {

    private final ConvenioRepository repository;
    private final ParqueaderoRepository parqueaderoRepository;
    private final UsuarioNombreResolver nombres;
    private final ControlAcceso acceso;

    @Transactional(readOnly = true)
    public List<ConvenioDTO> findByParqueadero(Long parqueaderoId) {
        acceso.exigirAsignadoSiEsPersonal(parqueaderoId);
        return repository.findByParqueaderoId(parqueaderoId).stream().map(this::toDTO).toList();
    }

    @Transactional
    @Auditable(tabla = "convenio", accion = "CREATE")
    public ConvenioDTO save(ConvenioDTO dto) {
        acceso.exigirEncargado();
        if (dto.getParqueaderoId() == null) {
            throw new BusinessException("parqueaderoId es obligatorio", "ERR_MISSING_FIELDS");
        }
        String tipo = tipoValido(dto);
        Parqueadero parqueadero = porId(parqueaderoRepository, "Parqueadero", dto.getParqueaderoId());
        acceso.exigirGestion(parqueadero);

        Convenio convenio = new Convenio();
        convenio.setParqueadero(parqueadero);
        convenio.setNombreComercio(dto.getNombreComercio());
        convenio.setNitComercio(dto.getNitComercio());
        convenio.setTipoDescuento(tipo);
        convenio.setValorDescuento(dto.getValorDescuento());
        convenio.setPorcentajeDescuento(dto.getPorcentajeDescuento());
        convenio.setMinutosGratis(dto.getMinutosGratis());
        convenio.setMontoMinimoCompra(dto.getMontoMinimoCompra());
        convenio.setFechaInicioVigencia(dto.getFechaInicioVigencia());
        convenio.setFechaFinVigencia(dto.getFechaFinVigencia());
        convenio.setActivo(dto.getActivo() == null || dto.getActivo());
        convenio.setCreadoPorUsuarioId(acceso.miUsuarioId());
        return toDTO(repository.save(convenio));
    }

    @Transactional
    @Auditable(tabla = "convenio", accion = "DESACTIVAR")
    public ConvenioDTO desactivar(Long id) {
        acceso.exigirEncargado();
        Convenio convenio = porId(repository, "Convenio", id);
        acceso.exigirGestion(convenio.getParqueadero());
        convenio.setActivo(false);
        convenio.setDesactivadoPorUsuarioId(acceso.miUsuarioId());
        convenio.setDesactivadoEn(LocalDateTime.now());
        return toDTO(convenio);
    }

    private static String tipoValido(ConvenioDTO dto) {
        String tipo = dto.getTipoDescuento() == null ? "" : dto.getTipoDescuento().toUpperCase(Locale.ROOT);
        switch (tipo) {
            case "MONTO_FIJO" -> exigir(positivo(dto.getValorDescuento()),
                    "valorDescuento > 0 obligatorio para MONTO_FIJO");
            case "PORCENTAJE" -> exigir(positivo(dto.getPorcentajeDescuento()) && dto.getPorcentajeDescuento() <= 100,
                    "porcentajeDescuento entre 1 y 100");
            case "MINUTOS_GRATIS" -> exigir(positivo(dto.getMinutosGratis()), "minutosGratis > 0 obligatorio");
            default -> throw new BusinessException("tipoDescuento debe ser MONTO_FIJO | PORCENTAJE | MINUTOS_GRATIS",
                    "ERR_INVALID_TIPO_DESCUENTO");
        }
        return tipo;
    }

    private static boolean positivo(Number valor) {
        return valor != null && valor.doubleValue() > 0;
    }

    private static void exigir(boolean valido, String mensaje) {
        if (!valido) throw new BusinessException(mensaje, "ERR_INVALID_VALUE");
    }

    private ConvenioDTO toDTO(Convenio c) {
        return new ConvenioDTO(c.getId(), c.getParqueadero().getId(), c.getNombreComercio(), c.getNitComercio(),
                c.getTipoDescuento(), c.getValorDescuento(), c.getPorcentajeDescuento(), c.getMinutosGratis(),
                c.getMontoMinimoCompra(), c.getFechaInicioVigencia(), c.getFechaFinVigencia(), c.getActivo(),
                c.getCreadoPorUsuarioId(), nombres.nombreOf(c.getCreadoPorUsuarioId()),
                c.getDesactivadoPorUsuarioId(), nombres.nombreOf(c.getDesactivadoPorUsuarioId()), c.getDesactivadoEn());
    }
}
