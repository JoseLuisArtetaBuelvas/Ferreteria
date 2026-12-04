package com.ferreteria.inventario.integracion;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;

import com.ferreteria.inventario.repository.ProductoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Verifica que los reportes reflejan los movimientos de inventario registrados por la API:
 * entrada, salida y ajuste de la pintura PIN-001 (stock mínimo 4).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReportesConMovimientosIntegracionTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductoRepository productoRepository;

    private Long pinturaId;

    @BeforeEach
    void registrarMovimientos() throws Exception {
        pinturaId = productoRepository.findAll().stream()
                .filter(producto -> producto.getCodigo().equals("PIN-001"))
                .findFirst()
                .orElseThrow()
                .getId();

        // Compra de 10 galones a $60.000, venta de 8 (quedan 2) y conteo físico que encuentra 3.
        enviar("/api/movimientos/entradas", """
                {"productoId": %d, "cantidad": 10, "costoUnitario": 60000}""".formatted(pinturaId));
        enviar("/api/movimientos/salidas", """
                {"productoId": %d, "cantidad": 8}""".formatted(pinturaId));
        enviar("/api/movimientos/ajustes", """
                {"productoId": %d, "cantidadContada": 3, "motivo": "Conteo fisico de fin de mes"}""".formatted(pinturaId));
    }

    private void enviar(String ruta, String json) throws Exception {
        mockMvc.perform(post(ruta).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated());
    }

    @Test
    void productosMasMovidosSumaLasUnidadesRealmenteMovidas() throws Exception {
        // 10 que entraron + 8 que salieron + 1 de diferencia en el ajuste (de 2 a 3) = 19.
        // El ajuste no debe sumar la cantidad contada (3), sino lo que cambió el stock.
        mockMvc.perform(get("/api/reportes/productos-mas-movidos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigo").value("PIN-001"))
                .andExpect(jsonPath("$[0].totalMovimientos").value(3))
                .andExpect(jsonPath("$[0].cantidadTotalMovida").value(19));
    }

    @Test
    void stockBajoIncluyeAlProductoQueQuedoEnElMinimoODebajo() throws Exception {
        mockMvc.perform(get("/api/reportes/stock-bajo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.codigo == 'PIN-001')].stockActual").value(hasItem(3.0)));
    }

    @Test
    void stockBajoExcluyeAlProductoQueSuperaElMinimo() throws Exception {
        enviar("/api/movimientos/entradas", """
                {"productoId": %d, "cantidad": 5, "costoUnitario": 60000}""".formatted(pinturaId));

        mockMvc.perform(get("/api/reportes/stock-bajo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].codigo").value(not(hasItem("PIN-001"))));
    }

    @Test
    void valorPorCategoriaMultiplicaStockPorCostoPromedio() throws Exception {
        // 3 galones x $60.000 = $180.000 en la categoría Pinturas.
        mockMvc.perform(get("/api/reportes/valor-inventario-categoria"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.categoriaNombre == 'Pinturas')].valorTotal").value(hasItem(180000.0)));
    }
}
