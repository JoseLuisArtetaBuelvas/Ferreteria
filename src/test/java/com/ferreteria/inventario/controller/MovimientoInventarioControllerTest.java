package com.ferreteria.inventario.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ferreteria.inventario.dto.PaginaResponse;
import com.ferreteria.inventario.dto.movimiento.EntradaRequest;
import com.ferreteria.inventario.dto.movimiento.FiltroMovimientos;
import com.ferreteria.inventario.dto.movimiento.KardexLineaResponse;
import com.ferreteria.inventario.dto.movimiento.KardexResponse;
import com.ferreteria.inventario.dto.movimiento.MovimientoResponse;
import com.ferreteria.inventario.dto.movimiento.SalidaRequest;
import com.ferreteria.inventario.entity.TipoMovimiento;
import com.ferreteria.inventario.entity.UnidadMedida;
import com.ferreteria.inventario.exception.RecursoNoEncontradoException;
import com.ferreteria.inventario.exception.ReglaNegocioException;
import com.ferreteria.inventario.service.MovimientoInventarioService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Pageable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(MovimientoInventarioController.class)
class MovimientoInventarioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MovimientoInventarioService servicio;

    private static MovimientoResponse movimiento(TipoMovimiento tipo, String alerta) {
        return new MovimientoResponse(10L, 1L, "HER-001", "Martillo", tipo, new BigDecimal("5"),
                tipo == TipoMovimiento.ENTRADA ? new BigDecimal("23000") : null,
                new BigDecimal("10"), new BigDecimal("15"), new BigDecimal("21000"),
                "Compra", "FAC-1", LocalDateTime.of(2026, 12, 1, 10, 0), alerta);
    }

    @Test
    void registrarEntradaResponde201ConLocation() throws Exception {
        when(servicio.registrarEntrada(any(EntradaRequest.class))).thenReturn(movimiento(TipoMovimiento.ENTRADA, null));

        mockMvc.perform(post("/api/movimientos/entradas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"productoId": 1, "cantidad": 5, "costoUnitario": 23000, "referencia": "FAC-1"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/movimientos/10"))
                .andExpect(jsonPath("$.tipo").value("ENTRADA"))
                .andExpect(jsonPath("$.stockResultante").value(15))
                .andExpect(jsonPath("$.alerta").doesNotExist());
    }

    @Test
    void entradaSinCostoUnitarioResponde400() throws Exception {
        mockMvc.perform(post("/api/movimientos/entradas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"productoId": 1, "cantidad": 5}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles.costoUnitario").value("El costo unitario es obligatorio en una entrada"));
        verifyNoInteractions(servicio);
    }

    @Test
    void salidaConCantidadNegativaResponde400() throws Exception {
        mockMvc.perform(post("/api/movimientos/salidas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"productoId": 1, "cantidad": -2}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles.cantidad").value("La cantidad debe ser mayor que cero"));
    }

    @Test
    void salidaConStockInsuficienteResponde422() throws Exception {
        when(servicio.registrarSalida(any(SalidaRequest.class)))
                .thenThrow(new ReglaNegocioException("Stock insuficiente: disponible 3, solicitado 5"));

        mockMvc.perform(post("/api/movimientos/salidas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"productoId": 1, "cantidad": 5}
                                """))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.mensaje").value("Stock insuficiente: disponible 3, solicitado 5"));
    }

    @Test
    void salidaConStockBajoIncluyeAlerta() throws Exception {
        when(servicio.registrarSalida(any(SalidaRequest.class)))
                .thenReturn(movimiento(TipoMovimiento.SALIDA, "Stock bajo: quedan 4 y el mínimo es 5"));

        mockMvc.perform(post("/api/movimientos/salidas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"productoId": 1, "cantidad": 6}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.alerta").value("Stock bajo: quedan 4 y el mínimo es 5"));
    }

    @Test
    void ajusteSinMotivoResponde400() throws Exception {
        mockMvc.perform(post("/api/movimientos/ajustes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"productoId": 1, "cantidadContada": 8}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles.motivo").value("El motivo es obligatorio en un ajuste"));
    }

    @Test
    void listarPasaLosFiltrosYOrdenaDelMasRecienteAlMasAntiguo() throws Exception {
        when(servicio.listar(any(FiltroMovimientos.class), any(Pageable.class))).thenReturn(
                new PaginaResponse<>(List.of(movimiento(TipoMovimiento.SALIDA, null)), 0, 5, 1, 1, true, true));

        mockMvc.perform(get("/api/movimientos")
                        .param("productoId", "1")
                        .param("tipo", "SALIDA")
                        .param("desde", "2026-12-01")
                        .param("hasta", "2026-12-31")
                        .param("tamano", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido[0].tipo").value("SALIDA"))
                .andExpect(jsonPath("$.totalElementos").value(1));

        ArgumentCaptor<FiltroMovimientos> filtro = ArgumentCaptor.forClass(FiltroMovimientos.class);
        ArgumentCaptor<Pageable> pagina = ArgumentCaptor.forClass(Pageable.class);
        verify(servicio).listar(filtro.capture(), pagina.capture());
        assertThat(filtro.getValue()).isEqualTo(new FiltroMovimientos(1L, TipoMovimiento.SALIDA,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)));
        assertThat(pagina.getValue().getPageSize()).isEqualTo(5);
        assertThat(pagina.getValue().getSort().getOrderFor("fecha").isDescending()).isTrue();
    }

    @Test
    void listarConTamanoMayorA100Responde400() throws Exception {
        mockMvc.perform(get("/api/movimientos").param("tamano", "500"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles.tamano").value("El tamaño máximo es 100"));
    }

    @Test
    void listarConTipoInexistenteResponde400() throws Exception {
        mockMvc.perform(get("/api/movimientos").param("tipo", "DEVOLUCION"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El parámetro 'tipo' tiene un valor inválido: DEVOLUCION"));
    }

    @Test
    void obtenerKardexResponde200() throws Exception {
        KardexLineaResponse linea = new KardexLineaResponse(10L, LocalDateTime.of(2026, 12, 1, 10, 0),
                TipoMovimiento.ENTRADA, "FAC-1", "Compra", new BigDecimal("15"), BigDecimal.ZERO,
                new BigDecimal("15"), new BigDecimal("21000"), new BigDecimal("21000"), new BigDecimal("315000.00"));
        when(servicio.obtenerKardex(1L, null, null)).thenReturn(new KardexResponse(1L, "HER-001", "Martillo",
                UnidadMedida.UNIDAD, new BigDecimal("15"), new BigDecimal("5"), false, new BigDecimal("21000"),
                new BigDecimal("315000.00"), null, null, new BigDecimal("15"), BigDecimal.ZERO, List.of(linea)));

        mockMvc.perform(get("/api/movimientos/kardex/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("HER-001"))
                .andExpect(jsonPath("$.valorInventario").value(315000.00))
                .andExpect(jsonPath("$.movimientos[0].entrada").value(15));
    }

    @Test
    void obtenerMovimientoInexistenteResponde404() throws Exception {
        when(servicio.obtenerPorId(99L)).thenThrow(RecursoNoEncontradoException.porId("Movimiento", 99L));

        mockMvc.perform(get("/api/movimientos/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Movimiento con id 99 no existe"));
    }
}
