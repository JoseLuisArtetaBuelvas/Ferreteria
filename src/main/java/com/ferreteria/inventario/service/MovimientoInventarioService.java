package com.ferreteria.inventario.service;

import com.ferreteria.inventario.dto.PaginaResponse;
import com.ferreteria.inventario.dto.movimiento.AjusteRequest;
import com.ferreteria.inventario.dto.movimiento.EntradaRequest;
import com.ferreteria.inventario.dto.movimiento.FiltroMovimientos;
import com.ferreteria.inventario.dto.movimiento.KardexResponse;
import com.ferreteria.inventario.dto.movimiento.MovimientoResponse;
import com.ferreteria.inventario.dto.movimiento.SalidaRequest;
import java.time.LocalDate;
import org.springframework.data.domain.Pageable;

/**
 * Registro y consulta de movimientos de inventario. Es el único lugar donde cambian
 * el stock y el costo promedio de un producto.
 */
public interface MovimientoInventarioService {

    MovimientoResponse registrarEntrada(EntradaRequest peticion);

    MovimientoResponse registrarSalida(SalidaRequest peticion);

    MovimientoResponse registrarAjuste(AjusteRequest peticion);

    MovimientoResponse obtenerPorId(Long id);

    PaginaResponse<MovimientoResponse> listar(FiltroMovimientos filtro, Pageable pagina);

    KardexResponse obtenerKardex(Long productoId, LocalDate desde, LocalDate hasta);
}
