package com.ferreteria.inventario.service;

import com.ferreteria.inventario.dto.ProveedorRequest;
import com.ferreteria.inventario.dto.ProveedorResponse;
import com.ferreteria.inventario.entity.Proveedor;
import com.ferreteria.inventario.exception.RecursoDuplicadoException;
import com.ferreteria.inventario.exception.RecursoNoEncontradoException;
import com.ferreteria.inventario.exception.ReglaNegocioException;
import com.ferreteria.inventario.repository.ProductoRepository;
import com.ferreteria.inventario.repository.ProveedorRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProveedorService {

    private final ProveedorRepository proveedorRepository;
    private final ProductoRepository productoRepository;

    @Transactional(readOnly = true)
    public List<ProveedorResponse> listarTodos(Boolean soloActivos) {
        List<Proveedor> proveedores = Boolean.TRUE.equals(soloActivos)
                ? proveedorRepository.findByActivoTrueOrderByNombreAsc()
                : proveedorRepository.findAllByOrderByNombreAsc();

        return proveedores.stream()
                .map(ProveedorResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProveedorResponse obtenerPorId(Long id) {
        Proveedor proveedor = buscarEntidadPorId(id);
        return ProveedorResponse.fromEntity(proveedor);
    }

    @Transactional
    public ProveedorResponse crear(ProveedorRequest request) {
        String nitNormalizado = request.nit().trim();

        if (proveedorRepository.existsByNitIgnoreCase(nitNormalizado)) {
            throw new RecursoDuplicadoException(
                    "Ya existe un proveedor registrado con el NIT: " + nitNormalizado);
        }

        Proveedor proveedor = new Proveedor();
        proveedor.setNit(nitNormalizado);
        proveedor.setNombre(request.nombre().trim());
        proveedor.setTelefono(normalizarTextoOpcional(request.telefono()));
        proveedor.setCorreo(normalizarCorreo(request.correo()));
        proveedor.setDireccion(normalizarTextoOpcional(request.direccion()));
        proveedor.setActivo(request.activo() != null ? request.activo() : true);

        Proveedor guardado = proveedorRepository.save(proveedor);
        return ProveedorResponse.fromEntity(guardado);
    }

    @Transactional
    public ProveedorResponse actualizar(Long id, ProveedorRequest request) {
        Proveedor proveedor = buscarEntidadPorId(id);
        String nitNormalizado = request.nit().trim();

        if (proveedorRepository.existsByNitIgnoreCaseAndIdNot(nitNormalizado, id)) {
            throw new RecursoDuplicadoException(
                    "Ya existe otro proveedor registrado con el NIT: " + nitNormalizado);
        }

        proveedor.setNit(nitNormalizado);
        proveedor.setNombre(request.nombre().trim());
        proveedor.setTelefono(normalizarTextoOpcional(request.telefono()));
        proveedor.setCorreo(normalizarCorreo(request.correo()));
        proveedor.setDireccion(normalizarTextoOpcional(request.direccion()));
        if (request.activo() != null) {
            proveedor.setActivo(request.activo());
        }

        Proveedor actualizado = proveedorRepository.save(proveedor);
        return ProveedorResponse.fromEntity(actualizado);
    }

    @Transactional
    public ProveedorResponse cambiarEstado(Long id, boolean activo) {
        Proveedor proveedor = buscarEntidadPorId(id);
        proveedor.setActivo(activo);
        return ProveedorResponse.fromEntity(proveedorRepository.save(proveedor));
    }

    @Transactional
    public void eliminar(Long id) {
        Proveedor proveedor = buscarEntidadPorId(id);

        if (productoRepository.existsByProveedorId(id)) {
            throw new ReglaNegocioException(
                    "No se puede eliminar el proveedor '" + proveedor.getNombre()
                            + "' porque tiene productos asociados");
        }

        proveedorRepository.delete(proveedor);
    }

    private Proveedor buscarEntidadPorId(Long id) {
        return proveedorRepository.findById(id)
                .orElseThrow(() -> RecursoNoEncontradoException.porId("Proveedor", id));
    }

    private String normalizarTextoOpcional(String texto) {
        return (texto == null || texto.isBlank()) ? null : texto.trim();
    }

    private String normalizarCorreo(String correo) {
        return (correo == null || correo.isBlank()) ? null : correo.trim().toLowerCase();
    }
}