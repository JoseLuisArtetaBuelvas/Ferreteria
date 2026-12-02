package com.ferreteria.inventario.service;

import com.ferreteria.inventario.dto.CategoriaRequest;
import com.ferreteria.inventario.dto.CategoriaResponse;
import com.ferreteria.inventario.entity.Categoria;
import com.ferreteria.inventario.exception.RecursoDuplicadoException;
import com.ferreteria.inventario.exception.RecursoNoEncontradoException;
import com.ferreteria.inventario.exception.ReglaNegocioException;
import com.ferreteria.inventario.repository.CategoriaRepository;
import com.ferreteria.inventario.repository.ProductoRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;

    @Transactional(readOnly = true)
    public List<CategoriaResponse> listarTodas(Boolean soloActivas) {
        List<Categoria> categorias = Boolean.TRUE.equals(soloActivas)
                ? categoriaRepository.findByActivoTrueOrderByNombreAsc()
                : categoriaRepository.findAllByOrderByNombreAsc();

        return categorias.stream()
                .map(CategoriaResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoriaResponse obtenerPorId(Long id) {
        Categoria categoria = buscarEntidadPorId(id);
        return CategoriaResponse.fromEntity(categoria);
    }

    @Transactional
    public CategoriaResponse crear(CategoriaRequest request) {
        String nombreNormalizado = request.nombre().trim();

        if (categoriaRepository.existsByNombreIgnoreCase(nombreNormalizado)) {
            throw new RecursoDuplicadoException(
                    "Ya existe una categoría registrada con el nombre: " + nombreNormalizado);
        }

        Categoria categoria = new Categoria();
        categoria.setNombre(nombreNormalizado);
        categoria.setDescripcion(normalizarTextoOpcional(request.descripcion()));
        categoria.setActivo(request.activo() != null ? request.activo() : true);

        Categoria guardada = categoriaRepository.save(categoria);
        return CategoriaResponse.fromEntity(guardada);
    }

    @Transactional
    public CategoriaResponse actualizar(Long id, CategoriaRequest request) {
        Categoria categoria = buscarEntidadPorId(id);
        String nombreNormalizado = request.nombre().trim();

        if (categoriaRepository.existsByNombreIgnoreCaseAndIdNot(nombreNormalizado, id)) {
            throw new RecursoDuplicadoException(
                    "Ya existe otra categoría registrada con el nombre: " + nombreNormalizado);
        }

        categoria.setNombre(nombreNormalizado);
        categoria.setDescripcion(normalizarTextoOpcional(request.descripcion()));
        if (request.activo() != null) {
            categoria.setActivo(request.activo());
        }

        Categoria actualizada = categoriaRepository.save(categoria);
        return CategoriaResponse.fromEntity(actualizada);
    }

    @Transactional
    public CategoriaResponse cambiarEstado(Long id, boolean activo) {
        Categoria categoria = buscarEntidadPorId(id);
        categoria.setActivo(activo);
        return CategoriaResponse.fromEntity(categoriaRepository.save(categoria));
    }

    @Transactional
    public void eliminar(Long id) {
        Categoria categoria = buscarEntidadPorId(id);

        if (productoRepository.existsByCategoriaId(id)) {
            throw new ReglaNegocioException(
                    "No se puede eliminar la categoría '" + categoria.getNombre()
                            + "' porque tiene productos asociados");
        }

        categoriaRepository.delete(categoria);
    }

    private Categoria buscarEntidadPorId(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> RecursoNoEncontradoException.porId("Categoría", id));
    }

    private String normalizarTextoOpcional(String texto) {
        return (texto == null || texto.isBlank()) ? null : texto.trim();
    }
}