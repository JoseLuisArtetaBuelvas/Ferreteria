package com.ferreteria.inventario.repository;

import com.ferreteria.inventario.entity.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ferreteria.inventario.dto.ProductoStockBajoResponse;
import com.ferreteria.inventario.dto.ValorInventarioCategoriaResponse;
import java.util.List;
import org.springframework.data.jpa.repository.Query;

public interface ProductoRepository extends JpaRepository<Producto, Long> {
    boolean existsByCategoriaId(Long categoriaId);
    boolean existsByProveedorId(Long proveedorId);
    @Query("""
            SELECT new com.ferreteria.inventario.dto.ProductoStockBajoResponse(
                p.id,
                p.codigo,
                p.nombre,
                p.stockActual,
                p.stockMinimo,
                c.nombre
            )
            FROM Producto p
            JOIN p.categoria c
            WHERE p.activo = true
              AND p.stockActual <= p.stockMinimo
            ORDER BY c.nombre ASC, p.nombre ASC
            """)
    List<ProductoStockBajoResponse> buscarProductosConStockBajo();

    @Query("""
            SELECT new com.ferreteria.inventario.dto.ValorInventarioCategoriaResponse(
                c.id,
                c.nombre,
                COALESCE(SUM(p.stockActual * p.costoPromedio), 0),
                COUNT(p.id)
            )
            FROM Producto p
            JOIN p.categoria c
            WHERE p.activo = true
            GROUP BY c.id, c.nombre
            ORDER BY c.nombre ASC
            """)
    List<ValorInventarioCategoriaResponse> calcularValorInventarioPorCategoria();
}

