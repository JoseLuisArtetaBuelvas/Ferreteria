package com.ferreteria.inventario.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ferreteria.inventario.dto.ProveedorRequest;
import com.ferreteria.inventario.dto.ProveedorResponse;
import com.ferreteria.inventario.entity.Proveedor;
import com.ferreteria.inventario.exception.RecursoDuplicadoException;
import com.ferreteria.inventario.exception.RecursoNoEncontradoException;
import com.ferreteria.inventario.exception.ReglaNegocioException;
import com.ferreteria.inventario.repository.ProductoRepository;
import com.ferreteria.inventario.repository.ProveedorRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProveedorServiceTest {

    @Mock
    private ProveedorRepository proveedorRepository;

    @Mock
    private ProductoRepository productoRepository;

    @InjectMocks
    private ProveedorService proveedorService;

    private Proveedor proveedorEjemplo;

    @BeforeEach
    void setUp() {
        proveedorEjemplo = new Proveedor();
        proveedorEjemplo.setId(1L);
        proveedorEjemplo.setNit("900123456-7");
        proveedorEjemplo.setNombre("Distribuidora Ferretera del Caribe S.A.S.");
        proveedorEjemplo.setTelefono("3001234567");
        proveedorEjemplo.setCorreo("ventas@ferrecaribe.com");
        proveedorEjemplo.setDireccion("Zona Industrial Mamonal, Cartagena");
        proveedorEjemplo.setActivo(true);
    }

    @Test
    void crear_cuandoDatosSonValidosYUnicos_guardaYRetornaProveedor() {
        ProveedorRequest request = new ProveedorRequest(
                "900123456-7",
                "Distribuidora Ferretera del Caribe S.A.S.",
                "3001234567",
                "ventas@ferrecaribe.com",
                "Zona Industrial Mamonal, Cartagena",
                true
        );

        when(proveedorRepository.existsByNitIgnoreCase("900123456-7")).thenReturn(false);
        when(proveedorRepository.save(any(Proveedor.class))).thenReturn(proveedorEjemplo);

        ProveedorResponse respuesta = proveedorService.crear(request);

        assertNotNull(respuesta);
        assertEquals(1L, respuesta.id());
        assertEquals("900123456-7", respuesta.nit());
        verify(proveedorRepository).save(any(Proveedor.class));
    }

    @Test
    void crear_cuandoNitYaExiste_lanzaRecursoDuplicadoException() {
        ProveedorRequest request = new ProveedorRequest(
                "900123456-7", "Otro Proveedor", "3000000000", "otro@correo.com", "Dirección", true);
        when(proveedorRepository.existsByNitIgnoreCase("900123456-7")).thenReturn(true);

        assertThrows(RecursoDuplicadoException.class, () -> proveedorService.crear(request));
        verify(proveedorRepository, never()).save(any());
    }

    @Test
    void actualizar_cuandoNitPerteneceAOtroProveedor_lanzaRecursoDuplicadoException() {
        ProveedorRequest request = new ProveedorRequest(
                "800555444-2", "Distribuidora Actualizada", "3001234567", "ventas@ferrecaribe.com", "Dirección", true);
        when(proveedorRepository.findById(1L)).thenReturn(Optional.of(proveedorEjemplo));
        when(proveedorRepository.existsByNitIgnoreCaseAndIdNot("800555444-2", 1L)).thenReturn(true);

        assertThrows(RecursoDuplicadoException.class, () -> proveedorService.actualizar(1L, request));
        verify(proveedorRepository, never()).save(any());
    }

    @Test
    void obtenerPorId_cuandoNoExiste_lanzaRecursoNoEncontradoException() {
        when(proveedorRepository.findById(50L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> proveedorService.obtenerPorId(50L));
    }

    @Test
    void eliminar_cuandoNoTieneProductosAsociados_eliminaCorrectamente() {
        when(proveedorRepository.findById(1L)).thenReturn(Optional.of(proveedorEjemplo));
        when(productoRepository.existsByProveedorId(1L)).thenReturn(false);

        proveedorService.eliminar(1L);

        verify(proveedorRepository).delete(proveedorEjemplo);
    }

    @Test
    void eliminar_cuandoTieneProductosAsociados_lanzaReglaNegocioException() {
        when(proveedorRepository.findById(1L)).thenReturn(Optional.of(proveedorEjemplo));
        when(productoRepository.existsByProveedorId(1L)).thenReturn(true);

        assertThrows(ReglaNegocioException.class, () -> proveedorService.eliminar(1L));
        verify(proveedorRepository, never()).delete(any());
    }
}