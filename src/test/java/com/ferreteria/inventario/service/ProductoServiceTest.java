package com.ferreteria.inventario.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ferreteria.inventario.dto.ProductoRequest;
import com.ferreteria.inventario.dto.ProductoResponse;
import com.ferreteria.inventario.entity.Categoria;
import com.ferreteria.inventario.entity.Producto;
import com.ferreteria.inventario.entity.Proveedor;
import com.ferreteria.inventario.entity.UnidadMedida;
import com.ferreteria.inventario.exception.RecursoDuplicadoException;
import com.ferreteria.inventario.exception.RecursoNoEncontradoException;
import com.ferreteria.inventario.exception.ReglaNegocioException;
import com.ferreteria.inventario.repository.CategoriaRepository;
import com.ferreteria.inventario.repository.MovimientoInventarioRepository;
import com.ferreteria.inventario.repository.ProductoRepository;
import com.ferreteria.inventario.repository.ProveedorRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProductoServiceTest {

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private ProveedorRepository proveedorRepository;

    @Mock
    private MovimientoInventarioRepository movimientoInventarioRepository;

    @InjectMocks
    private ProductoService productoService;

    private Categoria categoria;
    private Proveedor proveedor;
    private Producto martillo;

    @BeforeEach
    void setUp() {
        categoria = new Categoria();
        categoria.setId(1L);
        categoria.setNombre("Herramientas manuales");
        categoria.setActivo(true);

        proveedor = new Proveedor();
        proveedor.setId(1L);
        proveedor.setNombre("Distribuidora Ferretera del Caribe S.A.S.");
        proveedor.setActivo(true);

        martillo = new Producto();
        martillo.setId(1L);
        martillo.setCodigo("HER-001");
        martillo.setNombre("Martillo de uña 16 oz");
        martillo.setUnidadMedida(UnidadMedida.UNIDAD);
        martillo.setPrecioVenta(new BigDecimal("28000.00"));
        martillo.setStockMinimo(new BigDecimal("5"));
        martillo.setCategoria(categoria);
        martillo.setProveedor(proveedor);
    }

    private ProductoRequest solicitud(String codigo, UnidadMedida unidad, Long proveedorId) {
        return new ProductoRequest(codigo, " Martillo de uña 16 oz ", "Mango de fibra de vidrio", unidad,
                new BigDecimal("28000.00"), new BigDecimal("5"), 1L, proveedorId, null);
    }

    @Test
    void crear_conDatosValidos_normalizaElCodigoYArrancaConStockCero() {
        when(productoRepository.existsByCodigoIgnoreCase("HER-002")).thenReturn(false);
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoria));
        when(proveedorRepository.findById(1L)).thenReturn(Optional.of(proveedor));
        when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductoResponse respuesta = productoService.crear(solicitud("  her-002 ", UnidadMedida.UNIDAD, 1L));

        assertEquals("HER-002", respuesta.codigo());
        assertEquals("Martillo de uña 16 oz", respuesta.nombre());
        assertEquals(0, respuesta.stockActual().compareTo(BigDecimal.ZERO));
        assertEquals(0, respuesta.costoPromedio().compareTo(BigDecimal.ZERO));
        assertEquals("Herramientas manuales", respuesta.categoriaNombre());
        assertEquals(1L, respuesta.proveedorId());
        assertTrue(respuesta.activo());
        assertTrue(respuesta.stockBajo(), "Con stock 0 y mínimo 5 el producto arranca con stock bajo");
    }

    @Test
    void crear_sinProveedor_loDejaVacio() {
        when(productoRepository.existsByCodigoIgnoreCase("HER-002")).thenReturn(false);
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoria));
        when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductoResponse respuesta = productoService.crear(solicitud("HER-002", UnidadMedida.UNIDAD, null));

        assertNull(respuesta.proveedorId());
        verify(proveedorRepository, never()).findById(any());
    }

    @Test
    void crear_conCodigoRepetido_lanzaRecursoDuplicado() {
        when(productoRepository.existsByCodigoIgnoreCase("HER-001")).thenReturn(true);

        assertThrows(RecursoDuplicadoException.class,
                () -> productoService.crear(solicitud("her-001", UnidadMedida.UNIDAD, 1L)));
        verify(productoRepository, never()).save(any());
    }

    @Test
    void crear_conCategoriaInexistente_lanzaNoEncontrado() {
        when(productoRepository.existsByCodigoIgnoreCase("HER-002")).thenReturn(false);
        when(categoriaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> productoService.crear(solicitud("HER-002", UnidadMedida.UNIDAD, 1L)));
        verify(productoRepository, never()).save(any());
    }

    @Test
    void crear_conCategoriaInactiva_lanzaReglaNegocio() {
        categoria.setActivo(false);
        when(productoRepository.existsByCodigoIgnoreCase("HER-002")).thenReturn(false);
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoria));

        assertThrows(ReglaNegocioException.class,
                () -> productoService.crear(solicitud("HER-002", UnidadMedida.UNIDAD, 1L)));
    }

    @Test
    void crear_conProveedorInactivo_lanzaReglaNegocio() {
        proveedor.setActivo(false);
        when(productoRepository.existsByCodigoIgnoreCase("HER-002")).thenReturn(false);
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoria));
        when(proveedorRepository.findById(1L)).thenReturn(Optional.of(proveedor));

        assertThrows(ReglaNegocioException.class,
                () -> productoService.crear(solicitud("HER-002", UnidadMedida.UNIDAD, 1L)));
    }

    @Test
    void actualizar_noModificaElStockNiElCostoPromedio() {
        martillo.setStockActual(new BigDecimal("12"));
        martillo.setCostoPromedio(new BigDecimal("18500.00"));
        when(productoRepository.findById(1L)).thenReturn(Optional.of(martillo));
        when(productoRepository.existsByCodigoIgnoreCaseAndIdNot("HER-001", 1L)).thenReturn(false);
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoria));
        when(proveedorRepository.findById(1L)).thenReturn(Optional.of(proveedor));
        when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductoResponse respuesta = productoService.actualizar(1L, solicitud("HER-001", UnidadMedida.UNIDAD, 1L));

        assertEquals(0, respuesta.stockActual().compareTo(new BigDecimal("12")));
        assertEquals(0, respuesta.costoPromedio().compareTo(new BigDecimal("18500.00")));
        assertFalse(respuesta.stockBajo());
    }

    @Test
    void actualizar_cambiarUnidadConMovimientos_lanzaReglaNegocio() {
        when(productoRepository.findById(1L)).thenReturn(Optional.of(martillo));
        when(productoRepository.existsByCodigoIgnoreCaseAndIdNot("HER-001", 1L)).thenReturn(false);
        when(movimientoInventarioRepository.existsByProductoId(1L)).thenReturn(true);

        assertThrows(ReglaNegocioException.class,
                () -> productoService.actualizar(1L, solicitud("HER-001", UnidadMedida.CAJA, 1L)));
        verify(productoRepository, never()).save(any());
    }

    @Test
    void actualizar_conCodigoDeOtroProducto_lanzaRecursoDuplicado() {
        when(productoRepository.findById(1L)).thenReturn(Optional.of(martillo));
        when(productoRepository.existsByCodigoIgnoreCaseAndIdNot("TOR-001", 1L)).thenReturn(true);

        assertThrows(RecursoDuplicadoException.class,
                () -> productoService.actualizar(1L, solicitud("TOR-001", UnidadMedida.UNIDAD, 1L)));
    }

    @Test
    void obtenerPorId_inexistente_lanzaNoEncontrado() {
        when(productoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> productoService.obtenerPorId(99L));
    }

    @Test
    void listar_sinTexto_usaComodinYConvierteFiltros() {
        when(productoRepository.buscar(null, false, "%")).thenReturn(List.of(martillo));

        List<ProductoResponse> respuesta = productoService.listar(null, null, "  ");

        assertEquals(1, respuesta.size());
        assertEquals("HER-001", respuesta.get(0).codigo());
    }

    @Test
    void listar_conTexto_buscaEnMinusculasEntreComodines() {
        when(productoRepository.buscar(1L, true, "%martillo%")).thenReturn(List.of(martillo));

        assertEquals(1, productoService.listar(1L, true, " Martillo ").size());
    }

    @Test
    void cambiarEstado_desactivaElProducto() {
        when(productoRepository.findById(1L)).thenReturn(Optional.of(martillo));
        when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));

        assertFalse(productoService.cambiarEstado(1L, false).activo());
    }

    @Test
    void eliminar_sinMovimientos_borraElProducto() {
        when(productoRepository.findById(1L)).thenReturn(Optional.of(martillo));
        when(movimientoInventarioRepository.existsByProductoId(1L)).thenReturn(false);

        productoService.eliminar(1L);

        ArgumentCaptor<Producto> borrado = ArgumentCaptor.forClass(Producto.class);
        verify(productoRepository).delete(borrado.capture());
        assertEquals("HER-001", borrado.getValue().getCodigo());
    }

    @Test
    void eliminar_conMovimientos_lanzaReglaNegocio() {
        when(productoRepository.findById(1L)).thenReturn(Optional.of(martillo));
        when(movimientoInventarioRepository.existsByProductoId(1L)).thenReturn(true);

        assertThrows(ReglaNegocioException.class, () -> productoService.eliminar(1L));
        verify(productoRepository, never()).delete(any());
    }
}
