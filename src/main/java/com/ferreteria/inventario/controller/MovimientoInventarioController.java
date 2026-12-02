package com.ferreteria.inventario.controller;

import com.ferreteria.inventario.dto.movimiento.AjusteRequest;
import com.ferreteria.inventario.dto.movimiento.EntradaRequest;
import com.ferreteria.inventario.dto.movimiento.MovimientoResponse;
import com.ferreteria.inventario.dto.movimiento.SalidaRequest;
import com.ferreteria.inventario.service.MovimientoInventarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/movimientos")
@Tag(name = "Movimientos de inventario", description = "Entradas, salidas, ajustes y kardex")
public class MovimientoInventarioController {

    private final MovimientoInventarioService servicio;

    public MovimientoInventarioController(MovimientoInventarioService servicio) {
        this.servicio = servicio;
    }

    @PostMapping("/entradas")
    @Operation(summary = "Registra una entrada (compra) y recalcula el costo promedio")
    public ResponseEntity<MovimientoResponse> registrarEntrada(@Valid @RequestBody EntradaRequest peticion) {
        return creado(servicio.registrarEntrada(peticion));
    }

    @PostMapping("/salidas")
    @Operation(summary = "Registra una salida (venta); falla si no hay stock suficiente")
    public ResponseEntity<MovimientoResponse> registrarSalida(@Valid @RequestBody SalidaRequest peticion) {
        return creado(servicio.registrarSalida(peticion));
    }

    @PostMapping("/ajustes")
    @Operation(summary = "Registra un ajuste por conteo físico")
    public ResponseEntity<MovimientoResponse> registrarAjuste(@Valid @RequestBody AjusteRequest peticion) {
        return creado(servicio.registrarAjuste(peticion));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta un movimiento por su id")
    public MovimientoResponse obtenerPorId(@PathVariable Long id) {
        return servicio.obtenerPorId(id);
    }

    private ResponseEntity<MovimientoResponse> creado(MovimientoResponse movimiento) {
        return ResponseEntity.created(URI.create("/api/movimientos/" + movimiento.id())).body(movimiento);
    }
}
