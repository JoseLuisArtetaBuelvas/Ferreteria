package com.ferreteria.inventario.service;

import com.ferreteria.inventario.dto.movimiento.AjusteRequest;
import com.ferreteria.inventario.dto.movimiento.EntradaRequest;
import com.ferreteria.inventario.dto.movimiento.MovimientoResponse;
import com.ferreteria.inventario.dto.movimiento.SalidaRequest;

/**
 * Registro de movimientos de inventario. Es el único lugar donde cambian
 * el stock y el costo promedio de un producto.
 */
public interface MovimientoInventarioService {

    MovimientoResponse registrarEntrada(EntradaRequest peticion);

    MovimientoResponse registrarSalida(SalidaRequest peticion);

    MovimientoResponse registrarAjuste(AjusteRequest peticion);

    MovimientoResponse obtenerPorId(Long id);
}
