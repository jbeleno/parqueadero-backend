package com.usco.parqueaderos_api.ticket.service;

import com.usco.parqueaderos_api.audit.aspect.Auditable;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.billing.entity.Factura;
import com.usco.parqueaderos_api.billing.service.EmisorFacturas;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.common.exception.ResourceNotFoundException;
import com.usco.parqueaderos_api.common.validation.MotivoValidator;
import com.usco.parqueaderos_api.subscription.service.SaldoService;
import com.usco.parqueaderos_api.ticket.dto.TicketDTO;
import com.usco.parqueaderos_api.ticket.entity.Ticket;
import com.usco.parqueaderos_api.ticket.event.TicketCerradoEvent;
import com.usco.parqueaderos_api.ticket.repository.TicketRepository;
import com.usco.parqueaderos_api.user.service.UsuarioNombreResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;

/** Salidas y anulaciones que registra una persona. */
@Service
@RequiredArgsConstructor
public class SalidaService {

    private final TicketRepository ticketRepository;
    private final CierreTicket cierre;
    private final SaldoService saldos;
    private final EmisorFacturas facturas;
    private final ApplicationEventPublisher eventos;
    private final UsuarioNombreResolver nombres;
    private final TicketMapper mapper;
    private final ControlAcceso acceso;

    @Transactional
    @Auditable(tabla = "ticket", accion = "CERRAR")
    public TicketDTO registrarSalida(Long id) {
        return cerrar(operable(id));
    }

    /** Solo mira el estado que se pide: cerrar o anular un ticket en curso. */
    @Transactional
    @Auditable(tabla = "ticket", accion = "UPDATE")
    public TicketDTO cambiarEstado(Long id, String pedido) {
        Ticket ticket = operable(id);
        if (pedido == null || pedido.equalsIgnoreCase(ticket.getEstado())) return mapper.toDTO(ticket);
        if (!ticket.enCurso()) {
            throw new BusinessException("Solo se puede modificar un ticket EN_CURSO. Estado actual: " + ticket.getEstado(),
                    "ERR_INVALID_TRANSITION");
        }
        return switch (pedido.toUpperCase(Locale.ROOT)) {
            case Ticket.CERRADO -> cerrar(ticket);
            case Ticket.ANULADO -> anular(ticket, null);
            default -> throw new BusinessException("Estado destino invalido: " + pedido, "ERR_INVALID_STATE");
        };
    }

    /** Un ticket cerrado también se anula: se devuelve el saldo que gastó y cae su factura si nadie la ha pagado. */
    @Transactional
    @Auditable(tabla = "ticket", accion = "ANULAR", requiereMotivo = true)
    public TicketDTO anular(Long id, String motivo) {
        acceso.exigirOperador();
        if (motivo == null || motivo.trim().length() < MotivoValidator.DEFAULT_MIN_CHARS) {
            throw new BusinessException("Motivo obligatorio (min 10 caracteres)", "ERR_MISSING_FIELDS");
        }
        Ticket ticket = operable(id);
        if (!ticket.enCurso() && !Ticket.CERRADO.equals(ticket.getEstado())) {
            throw new BusinessException("Solo se puede anular un ticket EN_CURSO o CERRADO. Estado: " + ticket.getEstado(),
                    "ERR_INVALID_TRANSITION");
        }
        return anular(ticket, motivo);
    }

    @Transactional
    @Auditable(tabla = "ticket", accion = "DELETE_FISICO", requiereMotivo = true)
    public void eliminar(Long id) {
        acceso.exigirSuperAdmin();
        ticketRepository.delete(porId(ticketRepository, "Ticket", id));
    }

    private Ticket operable(Long id) {
        acceso.exigirOperador();
        Ticket ticket = ticketRepository.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Ticket", id));
        acceso.exigirGestion(ticket.getParqueadero());
        return ticket;
    }

    private TicketDTO cerrar(Ticket ticket) {
        Long operador = acceso.miUsuarioId();
        cierre.cerrar(ticket, operador, nombres.nombreOf(operador));
        return mapper.toDTO(ticket);
    }

    private TicketDTO anular(Ticket ticket, String motivo) {
        boolean ocupabaElPunto = ticket.enCurso();
        ticket.anular(motivo, acceso.miUsuarioId());
        saldos.reversarConsumo(ticket);
        facturas.vigente(ticket).filter(factura -> Factura.PENDIENTE.equals(factura.getEstado()))
                .ifPresent(factura -> factura.setEstado(Factura.ANULADA));
        if (ocupabaElPunto) {
            eventos.publishEvent(new TicketCerradoEvent(this, ticket.getId(), ticket.getParqueadero().getId(),
                    ticket.getPuntoParqueo().getId()));
        }
        return mapper.toDTO(ticket);
    }
}
