package com.ferreteria.inventario.repository;

import com.ferreteria.inventario.dto.ProductoMasMovidoResponse;
import com.ferreteria.inventario.entity.MovimientoInventario;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MovimientoInventarioRepository extends JpaRepository<MovimientoInventario, Long> {

    boolean existsByProductoId(Long productoId);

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


