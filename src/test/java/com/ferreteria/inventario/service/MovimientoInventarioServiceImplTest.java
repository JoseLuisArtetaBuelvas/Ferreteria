package com.ferreteria.inventario.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ferreteria.inventario.dto.movimiento.AjusteRequest;
import com.ferreteria.inventario.dto.movimiento.EntradaRequest;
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
import java.util.List;
import java.util.Optional;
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

    @Test
    void obtenerPorIdInexistenteLanzaNoEncontrado() {
        when(movimientoRepository.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.obtenerPorId(7L))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("Movimiento con id 7 no existe");
    }
}
