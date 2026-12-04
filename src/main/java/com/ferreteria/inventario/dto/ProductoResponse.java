package com.ferreteria.inventario.dto;

import com.ferreteria.inventario.entity.Producto;
import com.ferreteria.inventario.entity.Proveedor;
import com.ferreteria.inventario.entity.UnidadMedida;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ProductoResponse(
        Long id,
        String codigo,
        String nombre,
        String descripcion,
        UnidadMedida unidadMedida,
        BigDecimal precioVenta,
        BigDecimal costoPromedio,
        BigDecimal stockActual,
        BigDecimal stockMinimo,
        boolean stockBajo,
        boolean activo,
        Long categoriaId,
        String categoriaNombre,
        Long proveedorId,
        String proveedorNombre,
        LocalDateTime fechaCreacion,
        LocalDateTime fechaActualizacion
) {
    public static ProductoResponse fromEntity(Producto producto) {
        Proveedor proveedor = producto.getProveedor();
        return new ProductoResponse(
                producto.getId(),
                producto.getCodigo(),
                producto.getNombre(),
                producto.getDescripcion(),
                producto.getUnidadMedida(),
                producto.getPrecioVenta(),
                producto.getCostoPromedio(),
                producto.getStockActual(),
                producto.getStockMinimo(),
                producto.getStockActual().compareTo(producto.getStockMinimo()) <= 0,
                producto.isActivo(),
                producto.getCategoria().getId(),
                producto.getCategoria().getNombre(),
                proveedor != null ? proveedor.getId() : null,
                proveedor != null ? proveedor.getNombre() : null,
                producto.getFechaCreacion(),
                producto.getFechaActualizacion()
        );
    }
}
