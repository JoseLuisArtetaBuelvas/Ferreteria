package com.ferreteria.inventario.repository;

import com.ferreteria.inventario.entity.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ferreteria.inventario.dto.ProductoStockBajoResponse;
import com.ferreteria.inventario.dto.ValorInventarioCategoriaResponse;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductoRepository extends JpaRepository<Producto, Long> {
    boolean existsByCategoriaId(Long categoriaId);
    boolean existsByProveedorId(Long proveedorId);
    boolean existsByCodigoIgnoreCase(String codigo);
    boolean existsByCodigoIgnoreCaseAndIdNot(String codigo, Long id);

    /**
     * Busca productos con filtros opcionales. Trae la categoría y el proveedor en la misma
     * consulta para no hacer una consulta extra por cada producto (N+1).
     *
     * @param patron texto en minúsculas entre comodines, o "%" para no filtrar
     */
    @Query("""
            SELECT p
            FROM Producto p
            JOIN FETCH p.categoria c
            LEFT JOIN FETCH p.proveedor
            WHERE (:categoriaId IS NULL OR c.id = :categoriaId)
              AND (:soloActivos = false OR p.activo = true)
              AND (LOWER(p.codigo) LIKE :patron OR LOWER(p.nombre) LIKE :patron)
            ORDER BY p.nombre ASC
            """)
    List<Producto> buscar(@Param("categoriaId") Long categoriaId,
                          @Param("soloActivos") boolean soloActivos,
                          @Param("patron") String patron);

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

