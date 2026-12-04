package com.ferreteria.inventario.controller;

import com.ferreteria.inventario.dto.PaginaResponse;
import com.ferreteria.inventario.dto.movimiento.AjusteRequest;
import com.ferreteria.inventario.dto.movimiento.EntradaRequest;
import com.ferreteria.inventario.dto.movimiento.FiltroMovimientos;
import com.ferreteria.inventario.dto.movimiento.KardexResponse;
import com.ferreteria.inventario.dto.movimiento.MovimientoResponse;
import com.ferreteria.inventario.dto.movimiento.SalidaRequest;
import com.ferreteria.inventario.entity.TipoMovimiento;
import com.ferreteria.inventario.service.MovimientoInventarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import java.time.LocalDate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/movimientos")
@Tag(name = "Movimientos de inventario", description = "Entradas, salidas, ajustes y kardex")
public class MovimientoInventarioController {

    private static final Sort MAS_RECIENTES_PRIMERO = Sort.by("fecha").descending().and(Sort.by("id").descending());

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

    @GetMapping
    @Operation(summary = "Lista movimientos, del más reciente al más antiguo, con filtros opcionales")
    public PaginaResponse<MovimientoResponse> listar(
            @RequestParam(required = false) Long productoId,
            @RequestParam(required = false) TipoMovimiento tipo,
            @Parameter(description = "Fecha inicial (aaaa-mm-dd), incluida")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @Parameter(description = "Fecha final (aaaa-mm-dd), incluida")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "La página no puede ser negativa") int pagina,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "El tamaño mínimo es 1")
            @Max(value = 100, message = "El tamaño máximo es 100") int tamano) {
        Pageable paginacion = PageRequest.of(pagina, tamano, MAS_RECIENTES_PRIMERO);
        return servicio.listar(new FiltroMovimientos(productoId, tipo, desde, hasta), paginacion);
    }

    @GetMapping("/kardex/{productoId}")
    @Operation(summary = "Kardex de un producto: saldo actual y movimientos en orden cronológico")
    public KardexResponse obtenerKardex(
            @PathVariable Long productoId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return servicio.obtenerKardex(productoId, desde, hasta);
    }

    private ResponseEntity<MovimientoResponse> creado(MovimientoResponse movimiento) {
        return ResponseEntity.created(URI.create("/api/movimientos/" + movimiento.id())).body(movimiento);
    }
}
