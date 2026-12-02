package com.ferreteria.inventario.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ferreteria.inventario.dto.movimiento.FiltroMovimientos;
import com.ferreteria.inventario.entity.MovimientoInventario;
import com.ferreteria.inventario.entity.Producto;
import com.ferreteria.inventario.entity.TipoMovimiento;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Verifica los filtros de movimientos contra la base de datos (H2 en modo PostgreSQL).
 */
@DataJpaTest
class MovimientoSpecificationsTest {

    @Autowired
    private MovimientoInventarioRepository movimientoRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private JdbcTemplate jdbc;

    private Producto martillo;
    private Producto tornillo;

    @BeforeEach
    void cargarMovimientos() {
        martillo = productoRepository.findAll().stream().filter(p -> p.getCodigo().equals("HER-001")).findFirst().orElseThrow();
        tornillo = productoRepository.findAll().stream().filter(p -> p.getCodigo().equals("TOR-001")).findFirst().orElseThrow();

        guardar(martillo, TipoMovimiento.ENTRADA, LocalDateTime.of(2026, 11, 30, 9, 0));
        guardar(martillo, TipoMovimiento.SALIDA, LocalDateTime.of(2026, 12, 1, 8, 0));
        guardar(martillo, TipoMovimiento.SALIDA, LocalDateTime.of(2026, 12, 1, 23, 59));
        guardar(martillo, TipoMovimiento.AJUSTE, LocalDateTime.of(2026, 12, 2, 0, 0));
        guardar(tornillo, TipoMovimiento.ENTRADA, LocalDateTime.of(2026, 12, 1, 12, 0));
    }

    /** La fecha la pone @CreationTimestamp; se corrige con SQL para controlar el escenario. */
    private void guardar(Producto producto, TipoMovimiento tipo, LocalDateTime fecha) {
        MovimientoInventario movimiento = new MovimientoInventario();
        movimiento.setProducto(producto);
        movimiento.setTipo(tipo);
        movimiento.setCantidad(BigDecimal.ONE);
        movimiento.setStockAnterior(BigDecimal.ZERO);
        movimiento.setStockResultante(BigDecimal.ONE);
        movimiento.setCostoPromedioResultante(BigDecimal.TEN);
        MovimientoInventario guardado = movimientoRepository.saveAndFlush(movimiento);
        jdbc.update("UPDATE movimiento_inventario SET fecha = ? WHERE id = ?", fecha, guardado.getId());
    }

    private List<MovimientoInventario> buscar(FiltroMovimientos filtro) {
        return movimientoRepository.findAll(MovimientoSpecifications.con(filtro), Sort.by("fecha", "id"));
    }

    @Test
    void sinFiltrosDevuelveTodos() {
        assertThat(buscar(new FiltroMovimientos(null, null, null, null))).hasSize(5);
    }

    @Test
    void filtraPorProductoYTipo() {
        List<MovimientoInventario> salidas = buscar(new FiltroMovimientos(martillo.getId(), TipoMovimiento.SALIDA, null, null));

        assertThat(salidas).hasSize(2).allMatch(m -> m.getTipo() == TipoMovimiento.SALIDA);
    }

    @Test
    void elRangoDeFechasIncluyeElDiaCompletoDeHasta() {
        LocalDate primeroDeDiciembre = LocalDate.of(2026, 12, 1);

        List<MovimientoInventario> delDia = buscar(new FiltroMovimientos(null, null, primeroDeDiciembre, primeroDeDiciembre));

        // 8:00 y 23:59 del martillo + 12:00 del tornillo; no entra el de las 00:00 del día 2
        assertThat(delDia).hasSize(3);
    }

    @Test
    void paginaYTraeElProductoEnLaMismaConsulta() {
        Page<MovimientoInventario> pagina = movimientoRepository.findAll(
                MovimientoSpecifications.con(new FiltroMovimientos(martillo.getId(), null, null, null)),
                PageRequest.of(0, 3, Sort.by("fecha").descending()));

        assertThat(pagina.getTotalElements()).isEqualTo(4);
        assertThat(pagina.getContent()).hasSize(3);
        assertThat(pagina.getContent().get(0).getTipo()).isEqualTo(TipoMovimiento.AJUSTE);
        assertThat(pagina.getContent().get(0).getProducto().getCodigo()).isEqualTo("HER-001");
    }
}
