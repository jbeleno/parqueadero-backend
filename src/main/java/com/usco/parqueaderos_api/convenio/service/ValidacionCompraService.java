package com.usco.parqueaderos_api.convenio.service;

import com.usco.parqueaderos_api.audit.aspect.Auditable;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.convenio.dto.ValidacionCompraDTO;
import com.usco.parqueaderos_api.convenio.entity.Convenio;
import com.usco.parqueaderos_api.convenio.entity.ValidacionCompra;
import com.usco.parqueaderos_api.convenio.repository.ConvenioRepository;
import com.usco.parqueaderos_api.convenio.repository.ValidacionCompraRepository;
import com.usco.parqueaderos_api.ticket.entity.Ticket;
import com.usco.parqueaderos_api.ticket.repository.TicketRepository;
import com.usco.parqueaderos_api.user.service.UsuarioNombreResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;

/** La compra en un comercio con convenio, que luego descuenta el cobro del ticket. */
@Service
@RequiredArgsConstructor
public class ValidacionCompraService {

    private final ValidacionCompraRepository repository;
    private final ConvenioRepository convenioRepository;
    private final TicketRepository ticketRepository;
    private final ConvenioDescuentoCalculator descuentos;
    private final UsuarioNombreResolver nombres;
    private final ControlAcceso acceso;

    @Transactional
    @Auditable(tabla = "validacion_compra", accion = "CREATE")
    public ValidacionCompraDTO registrar(ValidacionCompraDTO dto) {
        if (dto.getTicketId() == null || dto.getConvenioId() == null) {
            throw new BusinessException("ticketId y convenioId obligatorios", "ERR_MISSING_FIELDS");
        }
        if (dto.getMontoCompra() == null || dto.getMontoCompra() <= 0) {
            throw new BusinessException("montoCompra > 0", "ERR_INVALID_VALUE");
        }
        Ticket ticket = porId(ticketRepository, "Ticket", dto.getTicketId());
        Convenio convenio = porId(convenioRepository, "Convenio", dto.getConvenioId());
        acceso.exigirGestion(ticket.getParqueadero());
        if (!ticket.getParqueadero().getId().equals(convenio.getParqueadero().getId())) {
            throw new BusinessException("El convenio no aplica a este parqueadero", "ERR_CONVENIO_PARQUEADERO_MISMATCH");
        }
        if (!"EN_CURSO".equals(ticket.getEstado())) {
            throw new BusinessException("Solo se puede validar compra en tickets EN_CURSO", "ERR_TICKET_ESTADO");
        }
        if (!descuentos.descuenta(convenio, dto.getMontoCompra())) {
            throw new BusinessException("El convenio está inactivo, fuera de fechas o la compra no llega a su mínimo",
                    "ERR_CONVENIO_NO_APLICA");
        }

        ValidacionCompra validacion = new ValidacionCompra();
        validacion.setTicket(ticket);
        validacion.setConvenio(convenio);
        validacion.setMontoCompra(dto.getMontoCompra());
        validacion.setFolioExterno(dto.getFolioExterno());
        validacion.setRegistradoPorUsuarioId(acceso.miUsuarioId());
        return toDTO(repository.save(validacion));
    }

    private ValidacionCompraDTO toDTO(ValidacionCompra v) {
        return new ValidacionCompraDTO(v.getId(), v.getTicket().getId(), v.getConvenio().getId(),
                v.getConvenio().getNombreComercio(), v.getMontoCompra(), v.getFolioExterno(), v.getFechaAplicacion(),
                v.getDescuentoAplicado(), v.getRegistradoPorUsuarioId(), nombres.nombreOf(v.getRegistradoPorUsuarioId()));
    }
}
