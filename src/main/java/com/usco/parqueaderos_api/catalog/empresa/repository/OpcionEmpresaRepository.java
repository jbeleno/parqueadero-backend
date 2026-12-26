package com.usco.parqueaderos_api.catalog.empresa.repository;

import com.usco.parqueaderos_api.catalog.empresa.entity.OpcionEmpresa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

import java.util.List;

@NoRepositoryBean
public interface OpcionEmpresaRepository<T extends OpcionEmpresa> extends JpaRepository<T, Long> {

    List<T> findByEmpresaIdAndActivoTrueOrderByOrdenDisplayAsc(Long empresaId);
}
