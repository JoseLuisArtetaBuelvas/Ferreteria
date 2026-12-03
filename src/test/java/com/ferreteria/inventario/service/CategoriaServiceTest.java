package com.ferreteria.inventario.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ferreteria.inventario.dto.CategoriaRequest;
import com.ferreteria.inventario.dto.CategoriaResponse;
import com.ferreteria.inventario.entity.Categoria;
import com.ferreteria.inventario.exception.RecursoDuplicadoException;
import com.ferreteria.inventario.exception.RecursoNoEncontradoException;
import com.ferreteria.inventario.exception.ReglaNegocioException;
import com.ferreteria.inventario.repository.CategoriaRepository;
import com.ferreteria.inventario.repository.ProductoRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CategoriaServiceTest {

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private ProductoRepository productoRepository;

    @InjectMocks
    private CategoriaService categoriaService;

    private Categoria categoriaEjemplo;

    @BeforeEach
    void setUp() {
        categoriaEjemplo = new Categoria();
        categoriaEjemplo.setId(1L);
        categoriaEjemplo.setNombre("Herramientas Manuales");
        categoriaEjemplo.setDescripcion("Martillos, destornilladores y llaves");
        categoriaEjemplo.setActivo(true);
    }

    @Test
    void crear_cuandoNombreEsUnico_guardaYRetornaCategoria() {
        CategoriaRequest request = new CategoriaRequest("Herramientas Manuales", "Martillos y llaves", true);
        when(categoriaRepository.existsByNombreIgnoreCase("Herramientas Manuales")).thenReturn(false);
        when(categoriaRepository.save(any(Categoria.class))).thenReturn(categoriaEjemplo);

        CategoriaResponse respuesta = categoriaService.crear(request);

        assertNotNull(respuesta);
        assertEquals(1L, respuesta.id());
        assertEquals("Herramientas Manuales", respuesta.nombre());
        assertTrue(respuesta.activo());
        verify(categoriaRepository).save(any(Categoria.class));
    }

    @Test
    void crear_cuandoNombreYaExiste_lanzaRecursoDuplicadoException() {
        CategoriaRequest request = new CategoriaRequest("Herramientas Manuales", "Descripción", true);
        when(categoriaRepository.existsByNombreIgnoreCase("Herramientas Manuales")).thenReturn(true);

        assertThrows(RecursoDuplicadoException.class, () -> categoriaService.crear(request));
        verify(categoriaRepository, never()).save(any());
    }

    @Test
    void obtenerPorId_cuandoNoExiste_lanzaRecursoNoEncontradoException() {
        when(categoriaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> categoriaService.obtenerPorId(99L));
    }

    @Test
    void actualizar_cuandoNombrePerteneceAOtraCategoria_lanzaRecursoDuplicadoException() {
        CategoriaRequest request = new CategoriaRequest("Plomería", "Tubos PVC", true);
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoriaEjemplo));
        when(categoriaRepository.existsByNombreIgnoreCaseAndIdNot("Plomería", 1L)).thenReturn(true);

        assertThrows(RecursoDuplicadoException.class, () -> categoriaService.actualizar(1L, request));
        verify(categoriaRepository, never()).save(any());
    }

    @Test
    void eliminar_cuandoNoTieneProductosAsociados_eliminaCorrectamente() {
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoriaEjemplo));
        when(productoRepository.existsByCategoriaId(1L)).thenReturn(false);

        categoriaService.eliminar(1L);

        verify(categoriaRepository).delete(categoriaEjemplo);
    }

    @Test
    void eliminar_cuandoTieneProductosAsociados_lanzaReglaNegocioException() {
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoriaEjemplo));
        when(productoRepository.existsByCategoriaId(1L)).thenReturn(true);

        assertThrows(ReglaNegocioException.class, () -> categoriaService.eliminar(1L));
        verify(categoriaRepository, never()).delete(any());
    }
}