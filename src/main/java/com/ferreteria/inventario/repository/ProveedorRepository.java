package com.ferreteria.inventario.repository;

import com.ferreteria.inventario.entity.Proveedor;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProveedorRepository extends JpaRepository<Proveedor, Long> {
    boolean existsByNitIgnoreCase(String nit);
    boolean existsByNitIgnoreCaseAndIdNot(String nit, Long id);
    List<Proveedor> findByActivoTrueOrderByNombreAsc();
    List<Proveedor> findAllByOrderByNombreAsc();
}
