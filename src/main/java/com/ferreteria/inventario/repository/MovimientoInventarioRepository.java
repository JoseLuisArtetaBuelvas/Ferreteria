package com.ferreteria.inventario.repository;

import com.ferreteria.inventario.dto.ProductoMasMovidoResponse;
import com.ferreteria.inventario.entity.MovimientoInventario;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface MovimientoInventarioRepository
        extends JpaRepository<MovimientoInventario, Long>, JpaSpecificationExecutor<MovimientoInventario> {

    boolean existsByProductoId(Long productoId);

    /** Trae el producto en la misma consulta para no hacer una consulta extra por cada fila (N+1). */
    @Override
    @EntityGraph(attributePaths = "producto")
    Page<MovimientoInventario> findAll(Specification<MovimientoInventario> filtro, Pageable pagina);

    @Override
    @EntityGraph(attributePaths = "producto")
    List<MovimientoInventario> findAll(Specification<MovimientoInventario> filtro, Sort orden);

    /**
     * Unidades realmente movidas por producto. Se usa la diferencia de stock de cada
     * movimiento y no {@code cantidad}, porque en un AJUSTE {@code cantidad} es lo contado:
     * un conteo de 3 cuando había 2 movió 1 unidad, no 3.
     */
    @Query("""
            SELECT new com.ferreteria.inventario.dto.ProductoMasMovidoResponse(
                p.id,
                p.codigo,
                p.nombre,
                COUNT(m.id),
                COALESCE(SUM(ABS(m.stockResultante - m.stockAnterior)), 0)
            )
            FROM MovimientoInventario m
            JOIN m.producto p
            GROUP BY p.id, p.codigo, p.nombre
            ORDER BY COALESCE(SUM(ABS(m.stockResultante - m.stockAnterior)), 0) DESC, COUNT(m.id) DESC
            """)
    List<ProductoMasMovidoResponse> buscarProductosMasMovidos();
}
