package com.ferreteria.inventario.service;

import com.ferreteria.inventario.dto.ProductoMasMovidoResponse;
import com.ferreteria.inventario.dto.ProductoStockBajoResponse;
import com.ferreteria.inventario.dto.ValorInventarioCategoriaResponse;
import com.ferreteria.inventario.repository.MovimientoInventarioRepository;
import com.ferreteria.inventario.repository.ProductoRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReporteService {

    private final ProductoRepository productoRepository;
    private final MovimientoInventarioRepository movimientoInventarioRepository;

    public ReporteService(
            ProductoRepository productoRepository,
            MovimientoInventarioRepository movimientoInventarioRepository
    ) {
        this.productoRepository = productoRepository;
        this.movimientoInventarioRepository = movimientoInventarioRepository;
    }

    public List<ProductoStockBajoResponse> obtenerStockBajo() {
        return productoRepository.buscarProductosConStockBajo();
    }

    public List<ValorInventarioCategoriaResponse> obtenerValorInventarioPorCategoria() {
        return productoRepository.calcularValorInventarioPorCategoria();
    }

    public List<ProductoMasMovidoResponse> obtenerProductosMasMovidos() {
        return movimientoInventarioRepository.buscarProductosMasMovidos();
    }
}
