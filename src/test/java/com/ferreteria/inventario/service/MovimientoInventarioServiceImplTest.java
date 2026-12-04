package com.ferreteria.inventario.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ferreteria.inventario.dto.PaginaResponse;
import com.ferreteria.inventario.dto.movimiento.AjusteRequest;
import com.ferreteria.inventario.dto.movimiento.EntradaRequest;
import com.ferreteria.inventario.dto.movimiento.FiltroMovimientos;
import com.ferreteria.inventario.dto.movimiento.KardexLineaResponse;
import com.ferreteria.inventario.dto.movimiento.KardexResponse;
import com.ferreteria.inventario.dto.movimiento.MovimientoResponse;
import com.ferreteria.inventario.dto.movimiento.SalidaRequest;
import com.ferreteria.inventario.entity.MovimientoInventario;
import com.ferreteria.inventario.entity.Producto;
import com.ferreteria.inventario.entity.TipoMovimiento;
import com.ferreteria.inventario.entity.UnidadMedida;
import com.ferreteria.inventario.exception.RecursoNoEncontradoException;
import com.ferreteria.inventario.exception.ReglaNegocioException;
import com.ferreteria.inventario.repository.MovimientoInventarioRepository;
import com.ferreteria.inventario.repository.ProductoRepository;
import com.ferreteria.inventario.service.movimiento.CalculadoraAjuste;
import com.ferreteria.inventario.service.movimiento.CalculadoraEntrada;
import com.ferreteria.inventario.service.movimiento.CalculadoraSalida;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MovimientoInventarioServiceImplTest {

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private MovimientoInventarioRepository movimientoRepository;

    private MovimientoInventarioServiceImpl servicio;

    private Producto martillo;

    @BeforeEach
    void configurar() {
        // Calculadoras reales: se prueba el flujo completo del servicio, solo se simula la base de datos
        servicio = new MovimientoInventarioServiceImpl(productoRepository, movimientoRepository,
                List.of(new CalculadoraEntrada(), new CalculadoraSalida(), new CalculadoraAjuste()));

        martillo = new Producto();
        martillo.setId(1L);
        martillo.setCodigo("HER-001");
        martillo.setNombre("Martillo de uña 16 oz");
        martillo.setUnidadMedida(UnidadMedida.UNIDAD);
        martillo.setStockActual(new BigDecimal("10"));
        martillo.setCostoPromedio(new BigDecimal("20000"));
        martillo.setStockMinimo(new BigDecimal("5"));
    }

    private void productoExiste(Producto producto) {
        when(productoRepository.findById(producto.getId())).thenReturn(Optional.of(producto));
    }

    private void guardarDevuelveElMismoMovimiento() {
        when(movimientoRepository.save(any(MovimientoInventario.class))).thenAnswer(invocacion -> {
            MovimientoInventario movimiento = invocacion.getArgument(0);
            movimiento.setId(100L);
            return movimiento;
        });
    }

    @Test
    void registrarEntradaActualizaStockYCostoPromedioDelProducto() {
        productoExiste(martillo);
        guardarDevuelveElMismoMovimiento();

        MovimientoResponse respuesta = servicio.registrarEntrada(
                new EntradaRequest(1L, new BigDecimal("5"), new BigDecimal("23000"), "FAC-1", "Compra"));

        assertThat(martillo.getStockActual()).isEqualByComparingTo("15");
        assertThat(martillo.getCostoPromedio()).isEqualByComparingTo("21000");
        verify(productoRepository).save(martillo);

        assertThat(respuesta.id()).isEqualTo(100L);
        assertThat(respuesta.tipo()).isEqualTo(TipoMovimiento.ENTRADA);
        assertThat(respuesta.stockAnterior()).isEqualByComparingTo("10");
        assertThat(respuesta.stockResultante()).isEqualByComparingTo("15");
        assertThat(respuesta.costoPromedioResultante()).isEqualByComparingTo("21000");
        assertThat(respuesta.costoUnitario()).isEqualByComparingTo("23000");
        assertThat(respuesta.referencia()).isEqualTo("FAC-1");
        assertThat(respuesta.alerta()).isNull();
    }

    @Test
    void registrarSalidaGuardaElMovimientoConElSaldoAnteriorYResultante() {
        productoExiste(martillo);
        guardarDevuelveElMismoMovimiento();

        servicio.registrarSalida(new SalidaRequest(1L, new BigDecimal("3"), "VEN-1", "Venta"));

        ArgumentCaptor<MovimientoInventario> captor = ArgumentCaptor.forClass(MovimientoInventario.class);
        verify(movimientoRepository).save(captor.capture());
        MovimientoInventario guardado = captor.getValue();
        assertThat(guardado.getProducto()).isSameAs(martillo);
        assertThat(guardado.getTipo()).isEqualTo(TipoMovimiento.SALIDA);
        assertThat(guardado.getStockAnterior()).isEqualByComparingTo("10");
        assertThat(guardado.getStockResultante()).isEqualByComparingTo("7");
        assertThat(guardado.getCostoUnitario()).isNull();
        assertThat(guardado.getCostoPromedioResultante()).isEqualByComparingTo("20000");
    }

    @Test
    void salidaQueDejaElStockEnElMinimoIncluyeAlerta() {
        productoExiste(martillo);
        guardarDevuelveElMismoMovimiento();

        MovimientoResponse respuesta = servicio.registrarSalida(
                new SalidaRequest(1L, new BigDecimal("6"), null, null));

        assertThat(respuesta.alerta()).isEqualTo("Stock bajo: quedan 4 y el mínimo es 5");
    }

    @Test
    void salidaSinStockSuficienteNoGuardaNada() {
        productoExiste(martillo);

        assertThatThrownBy(() -> servicio.registrarSalida(new SalidaRequest(1L, new BigDecimal("11"), null, null)))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessage("Stock insuficiente: disponible 10, solicitado 11");

        verify(productoRepository, never()).save(any());
        verify(movimientoRepository, never()).save(any());
        assertThat(martillo.getStockActual()).isEqualByComparingTo("10");
    }

    @Test
    void registrarAjusteDejaElStockEnLaCantidadContada() {
        productoExiste(martillo);
        guardarDevuelveElMismoMovimiento();

        MovimientoResponse respuesta = servicio.registrarAjuste(
                new AjusteRequest(1L, new BigDecimal("8"), "Conteo mensual"));

        assertThat(martillo.getStockActual()).isEqualByComparingTo("8");
        assertThat(respuesta.tipo()).isEqualTo(TipoMovimiento.AJUSTE);
        assertThat(respuesta.cantidad()).isEqualByComparingTo("8");
        assertThat(respuesta.referencia()).isNull();
    }

    @Test
    void productoInexistenteLanzaNoEncontrado() {
        when(productoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.registrarSalida(new SalidaRequest(99L, BigDecimal.ONE, null, null)))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("Producto con id 99 no existe");
    }

    @Test
    void productoInactivoNoAdmiteMovimientos() {
        martillo.setActivo(false);
        productoExiste(martillo);

        assertThatThrownBy(() -> servicio.registrarEntrada(
                new EntradaRequest(1L, BigDecimal.ONE, new BigDecimal("1000"), null, null)))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("inactivo");
        verify(movimientoRepository, never()).save(any());
    }

    @Test
    void productoPorUnidadNoAdmiteCantidadesDecimales() {
        productoExiste(martillo);

        assertThatThrownBy(() -> servicio.registrarSalida(new SalidaRequest(1L, new BigDecimal("1.5"), null, null)))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessage("El producto HER-001 se maneja en UNIDAD y no admite cantidades decimales");
    }

    @Test
    void productoPorUnidadAceptaCantidadEnteraEscritaConDecimales() {
        productoExiste(martillo);
        guardarDevuelveElMismoMovimiento();

        servicio.registrarSalida(new SalidaRequest(1L, new BigDecimal("2.00"), null, null));

        assertThat(martillo.getStockActual()).isEqualByComparingTo("8");
    }

    @Test
    void productoPorMetroAceptaCantidadesDecimales() {
        Producto cable = new Producto();
        cable.setId(3L);
        cable.setCodigo("ELE-001");
        cable.setUnidadMedida(UnidadMedida.METRO);
        cable.setStockActual(new BigDecimal("100"));
        cable.setCostoPromedio(new BigDecimal("2000"));
        productoExiste(cable);
        guardarDevuelveElMismoMovimiento();

        servicio.registrarSalida(new SalidaRequest(3L, new BigDecimal("12.5"), null, null));

        assertThat(cable.getStockActual()).isEqualByComparingTo("87.5");
    }

    private MovimientoInventario movimientoGuardado(long id, TipoMovimiento tipo, String anterior,
                                                    String resultante, String costoPromedio) {
        MovimientoInventario movimiento = new MovimientoInventario();
        movimiento.setId(id);
        movimiento.setProducto(martillo);
        movimiento.setTipo(tipo);
        movimiento.setStockAnterior(new BigDecimal(anterior));
        movimiento.setStockResultante(new BigDecimal(resultante));
        movimiento.setCantidad(new BigDecimal(resultante).subtract(new BigDecimal(anterior)).abs());
        movimiento.setCostoPromedioResultante(new BigDecimal(costoPromedio));
        movimiento.setFecha(LocalDateTime.of(2026, 12, 1, 8, 0).plusHours(id));
        return movimiento;
    }

    @Test
    @SuppressWarnings("unchecked")
    void kardexConvierteCadaMovimientoEnEntradaOSalidaYTotaliza() {
        productoExiste(martillo);
        martillo.setStockActual(new BigDecimal("12"));
        martillo.setCostoPromedio(new BigDecimal("21000"));
        when(movimientoRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(
                movimientoGuardado(1, TipoMovimiento.ENTRADA, "0", "15", "21000"),
                movimientoGuardado(2, TipoMovimiento.SALIDA, "15", "11", "21000"),
                movimientoGuardado(3, TipoMovimiento.AJUSTE, "11", "12", "21000")));

        KardexResponse kardex = servicio.obtenerKardex(1L, null, null);

        assertThat(kardex.codigo()).isEqualTo("HER-001");
        assertThat(kardex.valorInventario()).isEqualByComparingTo("252000");
        assertThat(kardex.stockBajo()).isFalse();
        assertThat(kardex.totalEntradas()).isEqualByComparingTo("16");   // 15 de la compra + 1 sobrante
        assertThat(kardex.totalSalidas()).isEqualByComparingTo("4");
        assertThat(kardex.movimientos()).hasSize(3);

        KardexLineaResponse ajuste = kardex.movimientos().get(2);
        assertThat(ajuste.entrada()).isEqualByComparingTo("1");
        assertThat(ajuste.salida()).isEqualByComparingTo("0");
        assertThat(ajuste.saldo()).isEqualByComparingTo("12");
        assertThat(ajuste.valorSaldo()).isEqualByComparingTo("252000");
    }

    @Test
    void kardexDeProductoInexistenteLanzaNoEncontrado() {
        when(productoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.obtenerKardex(99L, null, null))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void rangoDeFechasInvertidoSeRechazaSinConsultar() {
        LocalDate desde = LocalDate.of(2026, 12, 10);
        LocalDate hasta = LocalDate.of(2026, 12, 1);

        assertThatThrownBy(() -> servicio.listar(new FiltroMovimientos(null, null, desde, hasta),
                PageRequest.of(0, 20)))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("no puede ser posterior");
        assertThatThrownBy(() -> servicio.obtenerKardex(1L, desde, hasta))
                .isInstanceOf(ReglaNegocioException.class);
        verifyNoInteractions(movimientoRepository);
    }

    @Test
    @SuppressWarnings("unchecked")
    void listarDevuelveLaPaginaConvertidaADto() {
        PageRequest pagina = PageRequest.of(0, 2);
        when(movimientoRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(
                new PageImpl<>(List.of(movimientoGuardado(1, TipoMovimiento.ENTRADA, "0", "15", "21000")), pagina, 3));

        PaginaResponse<MovimientoResponse> respuesta =
                servicio.listar(new FiltroMovimientos(1L, null, null, null), pagina);

        assertThat(respuesta.contenido()).hasSize(1);
        assertThat(respuesta.contenido().get(0).productoCodigo()).isEqualTo("HER-001");
        assertThat(respuesta.totalElementos()).isEqualTo(3);
        assertThat(respuesta.totalPaginas()).isEqualTo(2);
    }

    @Test
    void obtenerPorIdInexistenteLanzaNoEncontrado() {
        when(movimientoRepository.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.obtenerPorId(7L))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("Movimiento con id 7 no existe");
    }
}
