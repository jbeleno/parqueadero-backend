package com.usco.parqueaderos_api.parking.dto.config;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** El diseño completo de un parqueadero. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ParkingLotConfigDTO {
    private ParkingLotInfoDTO parkingLot;
    private List<FloorConfigDTO> floors;
}
