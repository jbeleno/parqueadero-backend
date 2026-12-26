package com.usco.parqueaderos_api.billing.service;

import com.usco.parqueaderos_api.auth.acceso.Alcance;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.billing.dto.DeudaVehiculoDTO;
import com.usco.parqueaderos_api.billing.entity.Factura;
import com.usco.parqueaderos_api.billing.repository.FacturaRepository;
import com.usco.parqueaderos_api.vehicle.entity.Vehiculo;
import com.usco.parqueaderos_api.vehicle.repository.VehiculoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Collectors;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;

@Service
@RequiredArgsConstructor
public class DeudaService {

    private final FacturaRepository facturaRepository;
    private final VehiculoRepository vehiculoRepository;
    private final FacturaMapper mapper;
    private final ControlAcceso acceso;

    /** Un cliente ve la de sus vehículos entera; quien opera, solo la de los parqueaderos que gestiona. */
    @Transactional(readOnly = true)
    public DeudaVehiculoDTO deudaPorVehiculo(Long vehiculoId) {
        Vehiculo vehiculo = porId(vehiculoRepository, "Vehiculo", vehiculoId);
        acceso.exigirVehiculoPropioSiEsCliente(vehiculo);
        boolean mio = acceso.alcance() == Alcance.PROPIO;
        return deuda(vehiculo, facturaRepository.findByVehiculoIdAndEstado(vehiculoId, Factura.PENDIENTE).stream()
                .filter(factura -> mio || acceso.gestiona(factura.getParqueadero())).toList());
    }

    /** Vehículos con facturas sin pagar, del que más debe al que menos. */
    @Transactional(readOnly = true)
    public List<DeudaVehiculoDTO> listarMorosos() {
        acceso.exigirAdministrador();
        Specification<Factura> pendientes = (factura, consulta, cb) -> cb.equal(factura.get("estado"), Factura.PENDIENTE);
        return facturaRepository.findAll(pendientes.and(acceso.visibles("parqueadero")), Sort.by("id")).stream()
                .collect(Collectors.groupingBy(factura -> factura.getVehiculo().getId(), LinkedHashMap::new, Collectors.toList()))
                .values().stream()
                .map(facturas -> deuda(facturas.getFirst().getVehiculo(), facturas))
                .sorted(Comparator.comparingDouble(DeudaVehiculoDTO::getTotalAdeudado).reversed())
                .toList();
    }

    private DeudaVehiculoDTO deuda(Vehiculo vehiculo, List<Factura> facturas) {
        return new DeudaVehiculoDTO(vehiculo.getId(), vehiculo.getPlaca(),
                facturas.stream().mapToDouble(Factura::getValorTotal).sum(), facturas.size(),
                facturas.stream().map(mapper::resumen).toList());
    }
}
