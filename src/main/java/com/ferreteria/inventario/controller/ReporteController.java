package com.ferreteria.inventario.controller;

import com.ferreteria.inventario.dto.ProductoMasMovidoResponse;
import com.ferreteria.inventario.dto.ProductoStockBajoResponse;
import com.ferreteria.inventario.dto.ValorInventarioCategoriaResponse;
import com.ferreteria.inventario.service.ReporteService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reportes")
public class ReporteController {

    private final ReporteService reporteService;

    public ReporteController(ReporteService reporteService) {
        this.reporteService = reporteService;
    }

    @GetMapping("/stock-bajo")
    public ResponseEntity<List<ProductoStockBajoResponse>> obtenerStockBajo() {
        return ResponseEntity.ok(reporteService.obtenerStockBajo());
    }

    @GetMapping("/valor-inventario-categoria")
    public ResponseEntity<List<ValorInventarioCategoriaResponse>> obtenerValorInventarioPorCategoria() {
        return ResponseEntity.ok(reporteService.obtenerValorInventarioPorCategoria());
    }

    @GetMapping("/productos-mas-movidos")
    public ResponseEntity<List<ProductoMasMovidoResponse>> obtenerProductosMasMovidos() {
        return ResponseEntity.ok(reporteService.obtenerProductosMasMovidos());
    }
}
