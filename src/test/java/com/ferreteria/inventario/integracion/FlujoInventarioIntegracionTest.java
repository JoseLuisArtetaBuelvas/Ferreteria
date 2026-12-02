package com.ferreteria.inventario.integracion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ferreteria.inventario.entity.Producto;
import com.ferreteria.inventario.repository.MovimientoInventarioRepository;
import com.ferreteria.inventario.repository.ProductoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/**
 * Prueba de punta a punta: HTTP -> controlador -> servicio -> base de datos (H2 con el esquema de Flyway).
 * Cada prueba se deshace al terminar (@Transactional), así no afecta a las demás.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FlujoInventarioIntegracionTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private MovimientoInventarioRepository movimientoRepository;

    /** PIN-001: pintura por galón, stock mínimo 4, arranca en 0. */
    private Long pinturaId;

    @BeforeEach
    void buscarProducto() {
        pinturaId = productoRepository.findAll().stream()
                .filter(producto -> producto.getCodigo().equals("PIN-001"))
                .findFirst()
                .orElseThrow()
                .getId();
    }

    private ResultActions enviar(String ruta, String json) throws Exception {
        return mockMvc.perform(post(ruta).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void compraVentaYConteoDejanStockCostoYKardexConsistentes() throws Exception {
        // 1. Primera compra: 10 galones a $60.000
        enviar("/api/movimientos/entradas", """
                {"productoId": %d, "cantidad": 10, "costoUnitario": 60000, "referencia": "FAC-001"}
                """.formatted(pinturaId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stockResultante").value(10))
                .andExpect(jsonPath("$.costoPromedioResultante").value(60000));

        // 2. Segunda compra más cara: (10 x 60.000 + 5 x 66.000) / 15 = 62.000
        enviar("/api/movimientos/entradas", """
                {"productoId": %d, "cantidad": 5, "costoUnitario": 66000, "referencia": "FAC-002"}
                """.formatted(pinturaId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stockResultante").value(15))
                .andExpect(jsonPath("$.costoPromedioResultante").value(62000));

        // 3. Venta de 12: quedan 3, por debajo del mínimo (4)
        enviar("/api/movimientos/salidas", """
                {"productoId": %d, "cantidad": 12, "referencia": "VEN-001"}
                """.formatted(pinturaId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stockResultante").value(3))
                .andExpect(jsonPath("$.alerta").value("Stock bajo: quedan 3 y el mínimo es 4"));

        // 4. Venta mayor al stock: se rechaza y no se guarda nada
        enviar("/api/movimientos/salidas", """
                {"productoId": %d, "cantidad": 5}
                """.formatted(pinturaId))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.mensaje").value("Stock insuficiente: disponible 3, solicitado 5"));

        // 5. Conteo físico: hay 2 galones (uno se dañó)
        enviar("/api/movimientos/ajustes", """
                {"productoId": %d, "cantidadContada": 2, "motivo": "Galón dañado en bodega"}
                """.formatted(pinturaId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stockAnterior").value(3))
                .andExpect(jsonPath("$.stockResultante").value(2));

        // 6. El kardex explica el saldo final
        mockMvc.perform(get("/api/movimientos/kardex/{id}", pinturaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockActual").value(2))
                .andExpect(jsonPath("$.costoPromedio").value(62000))
                .andExpect(jsonPath("$.valorInventario").value(124000))
                .andExpect(jsonPath("$.stockBajo").value(true))
                .andExpect(jsonPath("$.totalEntradas").value(15))
                .andExpect(jsonPath("$.totalSalidas").value(13))
                .andExpect(jsonPath("$.movimientos.length()").value(4))
                .andExpect(jsonPath("$.movimientos[0].referencia").value("FAC-001"))
                .andExpect(jsonPath("$.movimientos[3].tipo").value("AJUSTE"))
                .andExpect(jsonPath("$.movimientos[3].salida").value(1));

        // 7. Lo guardado en la base de datos coincide
        Producto pintura = productoRepository.findById(pinturaId).orElseThrow();
        assertThat(pintura.getStockActual()).isEqualByComparingTo("2");
        assertThat(pintura.getCostoPromedio()).isEqualByComparingTo("62000");
        assertThat(movimientoRepository.count()).isEqualTo(4);

        // 8. El listado filtra: solo una salida quedó registrada
        mockMvc.perform(get("/api/movimientos")
                        .param("productoId", pinturaId.toString())
                        .param("tipo", "SALIDA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.contenido[0].referencia").value("VEN-001"));
    }

    @Test
    void movimientoDeProductoInexistenteResponde404() throws Exception {
        enviar("/api/movimientos/entradas", """
                {"productoId": 9999, "cantidad": 1, "costoUnitario": 1000}
                """)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Producto con id 9999 no existe"));
    }

    @Test
    void martilloNoSeVendePorFracciones() throws Exception {
        Long martilloId = productoRepository.findAll().stream()
                .filter(producto -> producto.getCodigo().equals("HER-001"))
                .findFirst().orElseThrow().getId();

        enviar("/api/movimientos/entradas", """
                {"productoId": %d, "cantidad": 1.5, "costoUnitario": 20000}
                """.formatted(martilloId))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.mensaje")
                        .value("El producto HER-001 se maneja en UNIDAD y no admite cantidades decimales"));
    }
}
