package com.usco.parqueaderos_api.catalog.global.repository;

import com.usco.parqueaderos_api.catalog.global.entity.ItemCatalogo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

import java.util.List;

@NoRepositoryBean
public interface ItemCatalogoRepository<T extends ItemCatalogo> extends JpaRepository<T, Long> {

    List<T> findByEmpresaIdIsNullAndActivoTrueOrderByOrdenDisplayAsc();

    List<T> findByEmpresaIdAndActivoTrueOrderByOrdenDisplayAsc(Long empresaId);

    /** Los comunes y los de la empresa, también los archivados. */
    List<T> findByEmpresaIdIsNullOrEmpresaIdOrderByOrdenDisplayAsc(Long empresaId);
}
