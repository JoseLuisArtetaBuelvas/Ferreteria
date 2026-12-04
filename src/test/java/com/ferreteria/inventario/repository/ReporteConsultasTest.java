package com.ferreteria.inventario.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ferreteria.inventario.dto.ProductoMasMovidoResponse;
import com.ferreteria.inventario.dto.ProductoStockBajoResponse;
import com.ferreteria.inventario.dto.ValorInventarioCategoriaResponse;
import com.ferreteria.inventario.entity.MovimientoInventario;
import com.ferreteria.inventario.entity.Producto;
import com.ferreteria.inventario.entity.TipoMovimiento;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

/**
 * Verifica las consultas de los reportes contra el esquema de Flyway, con la pintura PIN-001
 * (stock mínimo 4): compra de 10 a $60.000, venta de 8 y conteo físico que encuentra 3.
 */
@DataJpaTest
class ReporteConsultasTest {

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private MovimientoInventarioRepository movimientoRepository;

    private Producto pintura;

    @BeforeEach
    void registrarMovimientos() {
        pintura = productoRepository.findAll().stream()
                .filter(producto -> producto.getCodigo().equals("PIN-001"))
                .findFirst()
                .orElseThrow();

        registrar(TipoMovimiento.ENTRADA, "10", "0", "10");
        registrar(TipoMovimiento.SALIDA, "8", "10", "2");
        registrar(TipoMovimiento.AJUSTE, "3", "2", "3");

        pintura.setStockActual(new BigDecimal("3"));
        pintura.setCostoPromedio(new BigDecimal("60000"));
        productoRepository.saveAndFlush(pintura);
    }

    private void registrar(TipoMovimiento tipo, String cantidad, String stockAnterior, String stockResultante) {
        MovimientoInventario movimiento = new MovimientoInventario();
        movimiento.setProducto(pintura);
        movimiento.setTipo(tipo);
        movimiento.setCantidad(new BigDecimal(cantidad));
        movimiento.setStockAnterior(new BigDecimal(stockAnterior));
        movimiento.setStockResultante(new BigDecimal(stockResultante));
        movimiento.setCostoPromedioResultante(new BigDecimal("60000"));
        if (tipo == TipoMovimiento.ENTRADA) {
            movimiento.setCostoUnitario(new BigDecimal("60000"));
        }
        if (tipo == TipoMovimiento.AJUSTE) {
            movimiento.setMotivo("Conteo físico");
        }
        movimientoRepository.saveAndFlush(movimiento);
    }

    @Test
    void productosMasMovidosSumaLasUnidadesRealmenteMovidasYNoLoContadoEnElAjuste() {
        // 10 que entraron + 8 que salieron + 1 de diferencia en el ajuste (de 2 a 3) = 19.
        ProductoMasMovidoResponse primero = movimientoRepository.buscarProductosMasMovidos().get(0);

        assertThat(primero.codigo()).isEqualTo("PIN-001");
        assertThat(primero.totalMovimientos()).isEqualTo(3);
        assertThat(primero.cantidadTotalMovida()).isEqualByComparingTo("19");
    }

    @Test
    void stockBajoIncluyeAlProductoEnElMinimoODebajo() {
        assertThat(productoRepository.buscarProductosConStockBajo())
                .extracting(ProductoStockBajoResponse::codigo)
                .contains("PIN-001");
    }

    @Test
    void stockBajoExcluyeAlProductoQueSuperaElMinimo() {
        pintura.setStockActual(new BigDecimal("8"));
        productoRepository.saveAndFlush(pintura);

        assertThat(productoRepository.buscarProductosConStockBajo())
                .extracting(ProductoStockBajoResponse::codigo)
                .doesNotContain("PIN-001");
    }

    @Test
    void valorPorCategoriaMultiplicaStockPorCostoPromedio() {
        // 3 galones x $60.000 = $180.000 en la categoría Pinturas.
        ValorInventarioCategoriaResponse pinturas = productoRepository.calcularValorInventarioPorCategoria().stream()
                .filter(fila -> fila.categoriaNombre().equals("Pinturas"))
                .findFirst()
                .orElseThrow();

        assertThat(pinturas.valorTotal()).isEqualByComparingTo("180000");
        assertThat(pinturas.totalProductos()).isEqualTo(1);
    }
}
