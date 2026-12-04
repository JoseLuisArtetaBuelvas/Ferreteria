package com.ferreteria.inventario.controller;

import com.ferreteria.inventario.dto.ProductoMasMovidoResponse;
import com.ferreteria.inventario.dto.ProductoStockBajoResponse;
import com.ferreteria.inventario.dto.ValorInventarioCategoriaResponse;
import com.ferreteria.inventario.service.ReporteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reportes")
@Tag(name = "Reportes", description = "Stock bajo, valor del inventario por categoría y productos más movidos")
public class ReporteController {

    private final ReporteService reporteService;

    public ReporteController(ReporteService reporteService) {
        this.reporteService = reporteService;
    }

    @GetMapping("/stock-bajo")
    @Operation(summary = "Productos con stock bajo",
            description = "Productos activos cuyo stock actual está en el mínimo o por debajo, para planear compras")
    public ResponseEntity<List<ProductoStockBajoResponse>> obtenerStockBajo() {
        return ResponseEntity.ok(reporteService.obtenerStockBajo());
    }

    @GetMapping("/valor-inventario-categoria")
    @Operation(summary = "Valor del inventario por categoría",
            description = "Suma de stock actual por costo promedio de los productos activos, agrupada por categoría")
    public ResponseEntity<List<ValorInventarioCategoriaResponse>> obtenerValorInventarioPorCategoria() {
        return ResponseEntity.ok(reporteService.obtenerValorInventarioPorCategoria());
    }

    @GetMapping("/productos-mas-movidos")
    @Operation(summary = "Productos más movidos",
            description = "Unidades realmente movidas por producto en entradas, salidas y ajustes, de mayor a menor")
    public ResponseEntity<List<ProductoMasMovidoResponse>> obtenerProductosMasMovidos() {
        return ResponseEntity.ok(reporteService.obtenerProductosMasMovidos());
    }
}
