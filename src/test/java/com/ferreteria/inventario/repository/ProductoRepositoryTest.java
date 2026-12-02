package com.ferreteria.inventario.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ferreteria.inventario.entity.Categoria;
import com.ferreteria.inventario.entity.Producto;
import com.ferreteria.inventario.entity.UnidadMedida;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * Verifica el mapeo de las entidades contra el esquema creado por Flyway.
 */
@DataJpaTest
class ProductoRepositoryTest {

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Test
    void cargaLosDatosInicialesDeLaMigracion() {
        assertThat(categoriaRepository.count()).isEqualTo(5);
        assertThat(productoRepository.count()).isEqualTo(5);
    }

    @Test
    void guardaProductoConValoresPorDefectoYFechas() {
        Producto guardado = productoRepository.saveAndFlush(nuevoProducto("PRU-001"));

        assertThat(guardado.getId()).isNotNull();
        assertThat(guardado.getStockActual()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(guardado.getCostoPromedio()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(guardado.getVersion()).isZero();
        assertThat(guardado.getFechaCreacion()).isNotNull();
        assertThat(guardado.isActivo()).isTrue();
    }

    @Test
    void rechazaCodigoDuplicado() {
        productoRepository.saveAndFlush(nuevoProducto("PRU-002"));

        assertThatThrownBy(() -> productoRepository.saveAndFlush(nuevoProducto("PRU-002")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private Producto nuevoProducto(String codigo) {
        Categoria categoria = categoriaRepository.findAll().get(0);
        Producto producto = new Producto();
        producto.setCodigo(codigo);
        producto.setNombre("Producto de prueba");
        producto.setUnidadMedida(UnidadMedida.UNIDAD);
        producto.setPrecioVenta(new BigDecimal("1000.00"));
        producto.setCategoria(categoria);
        return producto;
    }
}
