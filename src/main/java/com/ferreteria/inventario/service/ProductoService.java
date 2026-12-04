package com.ferreteria.inventario.service;

import com.ferreteria.inventario.dto.ProductoRequest;
import com.ferreteria.inventario.dto.ProductoResponse;
import com.ferreteria.inventario.entity.Categoria;
import com.ferreteria.inventario.entity.Producto;
import com.ferreteria.inventario.entity.Proveedor;
import com.ferreteria.inventario.exception.RecursoDuplicadoException;
import com.ferreteria.inventario.exception.RecursoNoEncontradoException;
import com.ferreteria.inventario.exception.ReglaNegocioException;
import com.ferreteria.inventario.repository.CategoriaRepository;
import com.ferreteria.inventario.repository.MovimientoInventarioRepository;
import com.ferreteria.inventario.repository.ProductoRepository;
import com.ferreteria.inventario.repository.ProveedorRepository;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductoService {

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final ProveedorRepository proveedorRepository;
    private final MovimientoInventarioRepository movimientoInventarioRepository;

    /**
     * Lista los productos ordenados por nombre, con filtros opcionales.
     *
     * @param categoriaId solo los de esa categoría
     * @param soloActivos solo los productos activos
     * @param texto       parte del código o del nombre, sin distinguir mayúsculas
     */
    @Transactional(readOnly = true)
    public List<ProductoResponse> listar(Long categoriaId, Boolean soloActivos, String texto) {
        String patron = (texto == null || texto.isBlank())
                ? "%"
                : "%" + texto.trim().toLowerCase(Locale.ROOT) + "%";

        return productoRepository.buscar(categoriaId, Boolean.TRUE.equals(soloActivos), patron).stream()
                .map(ProductoResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductoResponse obtenerPorId(Long id) {
        return ProductoResponse.fromEntity(buscarEntidadPorId(id));
    }

    @Transactional
    public ProductoResponse crear(ProductoRequest request) {
        String codigo = normalizarCodigo(request.codigo());

        if (productoRepository.existsByCodigoIgnoreCase(codigo)) {
            throw new RecursoDuplicadoException("Ya existe un producto registrado con el código: " + codigo);
        }

        Producto producto = new Producto();
        producto.setCodigo(codigo);
        copiarDatos(request, producto);
        producto.setActivo(request.activo() != null ? request.activo() : true);

        return ProductoResponse.fromEntity(productoRepository.save(producto));
    }

    @Transactional
    public ProductoResponse actualizar(Long id, ProductoRequest request) {
        Producto producto = buscarEntidadPorId(id);
        String codigo = normalizarCodigo(request.codigo());

        if (productoRepository.existsByCodigoIgnoreCaseAndIdNot(codigo, id)) {
            throw new RecursoDuplicadoException("Ya existe otro producto registrado con el código: " + codigo);
        }

        boolean cambiaUnidad = producto.getUnidadMedida() != request.unidadMedida();
        if (cambiaUnidad && movimientoInventarioRepository.existsByProductoId(id)) {
            throw new ReglaNegocioException(
                    "No se puede cambiar la unidad de medida del producto " + producto.getCodigo()
                            + " porque ya tiene movimientos de inventario");
        }

        producto.setCodigo(codigo);
        copiarDatos(request, producto);
        if (request.activo() != null) {
            producto.setActivo(request.activo());
        }

        return ProductoResponse.fromEntity(productoRepository.save(producto));
    }

    @Transactional
    public ProductoResponse cambiarEstado(Long id, boolean activo) {
        Producto producto = buscarEntidadPorId(id);
        producto.setActivo(activo);
        return ProductoResponse.fromEntity(productoRepository.save(producto));
    }

    /**
     * Elimina un producto que nunca ha tenido movimientos. Si ya tiene kardex se debe
     * desactivar, porque borrarlo haría perder la historia del inventario.
     */
    @Transactional
    public void eliminar(Long id) {
        Producto producto = buscarEntidadPorId(id);

        if (movimientoInventarioRepository.existsByProductoId(id)) {
            throw new ReglaNegocioException(
                    "No se puede eliminar el producto " + producto.getCodigo()
                            + " porque tiene movimientos de inventario; desactívelo en su lugar");
        }

        productoRepository.delete(producto);
    }

    private void copiarDatos(ProductoRequest request, Producto producto) {
        producto.setNombre(request.nombre().trim());
        producto.setDescripcion(normalizarTextoOpcional(request.descripcion()));
        producto.setUnidadMedida(request.unidadMedida());
        producto.setPrecioVenta(request.precioVenta());
        producto.setStockMinimo(request.stockMinimo());
        producto.setCategoria(buscarCategoriaActiva(request.categoriaId()));
        producto.setProveedor(request.proveedorId() != null ? buscarProveedorActivo(request.proveedorId()) : null);
    }

    private Categoria buscarCategoriaActiva(Long categoriaId) {
        Categoria categoria = categoriaRepository.findById(categoriaId)
                .orElseThrow(() -> RecursoNoEncontradoException.porId("Categoría", categoriaId));
        if (!categoria.isActivo()) {
            throw new ReglaNegocioException("La categoría '" + categoria.getNombre() + "' está inactiva");
        }
        return categoria;
    }

    private Proveedor buscarProveedorActivo(Long proveedorId) {
        Proveedor proveedor = proveedorRepository.findById(proveedorId)
                .orElseThrow(() -> RecursoNoEncontradoException.porId("Proveedor", proveedorId));
        if (!proveedor.isActivo()) {
            throw new ReglaNegocioException("El proveedor '" + proveedor.getNombre() + "' está inactivo");
        }
        return proveedor;
    }

    private Producto buscarEntidadPorId(Long id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> RecursoNoEncontradoException.porId("Producto", id));
    }

    private String normalizarCodigo(String codigo) {
        return codigo.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizarTextoOpcional(String texto) {
        return (texto == null || texto.isBlank()) ? null : texto.trim();
    }
}
