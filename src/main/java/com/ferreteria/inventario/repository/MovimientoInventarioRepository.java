package com.ferreteria.inventario.repository;

import com.ferreteria.inventario.entity.MovimientoInventario;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovimientoInventarioRepository extends JpaRepository<MovimientoInventario, Long> {
  @Query("""
            SELECT new com.ferreteria.inventario.dto.ProductoMasMovidoResponse(
                p.id,
                p.codigo,
                p.nombre,
                COUNT(m.id),
                COALESCE(SUM(m.cantidad), 0)
            )
            FROM MovimientoInventario m
            JOIN m.producto p
            GROUP BY p.id, p.codigo, p.nombre
            ORDER BY COALESCE(SUM(m.cantidad), 0) DESC, COUNT(m.id) DESC
            """)
    List<ProductoMasMovidoResponse> buscarProductosMasMovidos();
}


