package com.ferreteria.inventario.dto;

import com.ferreteria.inventario.entity.Proveedor;
import java.time.LocalDateTime;

public record ProveedorResponse(
        Long id,
        String nit,
        String nombre,
        String telefono,
        String correo,
        String direccion,
        boolean activo,
        LocalDateTime fechaCreacion,
        LocalDateTime fechaActualizacion
) {
    public static ProveedorResponse fromEntity(Proveedor proveedor) {
        return new ProveedorResponse(
                proveedor.getId(),
                proveedor.getNit(),
                proveedor.getNombre(),
                proveedor.getTelefono(),
                proveedor.getCorreo(),
                proveedor.getDireccion(),
                proveedor.isActivo(),
                proveedor.getFechaCreacion(),
                proveedor.getFechaActualizacion()
        );
    }
}
