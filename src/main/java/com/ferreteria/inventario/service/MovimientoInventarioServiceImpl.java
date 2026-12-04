package com.ferreteria.inventario.service;

import com.ferreteria.inventario.dto.PaginaResponse;
import com.ferreteria.inventario.dto.movimiento.AjusteRequest;
import com.ferreteria.inventario.dto.movimiento.EntradaRequest;
import com.ferreteria.inventario.dto.movimiento.FiltroMovimientos;
import com.ferreteria.inventario.dto.movimiento.KardexLineaResponse;
import com.ferreteria.inventario.dto.movimiento.KardexResponse;
import com.ferreteria.inventario.dto.movimiento.MovimientoResponse;
import com.ferreteria.inventario.dto.movimiento.SalidaRequest;
import com.ferreteria.inventario.entity.MovimientoInventario;
import com.ferreteria.inventario.entity.Producto;
import com.ferreteria.inventario.entity.TipoMovimiento;
import com.ferreteria.inventario.exception.RecursoNoEncontradoException;
import com.ferreteria.inventario.exception.ReglaNegocioException;
import com.ferreteria.inventario.mapper.MovimientoMapper;
import com.ferreteria.inventario.repository.MovimientoInventarioRepository;
import com.ferreteria.inventario.repository.MovimientoSpecifications;
import com.ferreteria.inventario.repository.ProductoRepository;
import com.ferreteria.inventario.service.movimiento.CalculadoraMovimiento;
import com.ferreteria.inventario.service.movimiento.SaldoInventario;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class MovimientoInventarioServiceImpl implements MovimientoInventarioService {

    /** El kardex se lee del movimiento más antiguo al más reciente. */
    private static final Sort ORDEN_CRONOLOGICO = Sort.by("fecha").ascending().and(Sort.by("id").ascending());

    private final ProductoRepository productoRepository;
    private final MovimientoInventarioRepository movimientoRepository;
    private final Map<TipoMovimiento, CalculadoraMovimiento> calculadoras = new EnumMap<>(TipoMovimiento.class);

    /**
     * Spring inyecta todas las implementaciones de {@link CalculadoraMovimiento};
     * se indexan por tipo para elegir la correcta sin if ni switch.
     */
    public MovimientoInventarioServiceImpl(ProductoRepository productoRepository,
                                           MovimientoInventarioRepository movimientoRepository,
                                           List<CalculadoraMovimiento> calculadoras) {
        this.productoRepository = productoRepository;
        this.movimientoRepository = movimientoRepository;
        calculadoras.forEach(calculadora -> this.calculadoras.put(calculadora.tipo(), calculadora));
    }

    @Override
    public MovimientoResponse registrarEntrada(EntradaRequest peticion) {
        return registrar(new DatosMovimiento(peticion.productoId(), TipoMovimiento.ENTRADA, peticion.cantidad(),
                peticion.costoUnitario(), peticion.motivo(), peticion.referencia()));
    }

    @Override
    public MovimientoResponse registrarSalida(SalidaRequest peticion) {
        return registrar(new DatosMovimiento(peticion.productoId(), TipoMovimiento.SALIDA, peticion.cantidad(),
                null, peticion.motivo(), peticion.referencia()));
    }

    @Override
    public MovimientoResponse registrarAjuste(AjusteRequest peticion) {
        return registrar(new DatosMovimiento(peticion.productoId(), TipoMovimiento.AJUSTE,
                peticion.cantidadContada(), null, peticion.motivo(), null));
    }

    @Override
    @Transactional(readOnly = true)
    public MovimientoResponse obtenerPorId(Long id) {
        return movimientoRepository.findById(id)
                .map(MovimientoMapper::aRespuesta)
                .orElseThrow(() -> RecursoNoEncontradoException.porId("Movimiento", id));
    }

    @Override
    @Transactional(readOnly = true)
    public PaginaResponse<MovimientoResponse> listar(FiltroMovimientos filtro, Pageable pagina) {
        validarRangoFechas(filtro.desde(), filtro.hasta());
        return PaginaResponse.de(movimientoRepository
                .findAll(MovimientoSpecifications.con(filtro), pagina)
                .map(MovimientoMapper::aRespuesta));
    }

    @Override
    @Transactional(readOnly = true)
    public KardexResponse obtenerKardex(Long productoId, LocalDate desde, LocalDate hasta) {
        validarRangoFechas(desde, hasta);
        Producto producto = productoRepository.findById(productoId)
                .orElseThrow(() -> RecursoNoEncontradoException.porId("Producto", productoId));

        List<KardexLineaResponse> lineas = movimientoRepository
                .findAll(MovimientoSpecifications.con(new FiltroMovimientos(productoId, null, desde, hasta)),
                        ORDEN_CRONOLOGICO)
                .stream()
                .map(MovimientoMapper::aLineaKardex)
                .toList();

        return new KardexResponse(
                producto.getId(),
                producto.getCodigo(),
                producto.getNombre(),
                producto.getUnidadMedida(),
                producto.getStockActual(),
                producto.getStockMinimo(),
                producto.tieneStockBajo(),
                producto.getCostoPromedio(),
                MovimientoMapper.valor(producto.getStockActual(), producto.getCostoPromedio()),
                desde,
                hasta,
                sumar(lineas, KardexLineaResponse::entrada),
                sumar(lineas, KardexLineaResponse::salida),
                lineas);
    }

    /**
     * Flujo común de los tres tipos, dentro de una sola transacción:
     * si algo falla, ni el stock ni el movimiento quedan guardados.
     */
    private MovimientoResponse registrar(DatosMovimiento datos) {
        Producto producto = productoRepository.findById(datos.productoId())
                .orElseThrow(() -> RecursoNoEncontradoException.porId("Producto", datos.productoId()));
        validarProductoActivo(producto);
        validarCantidad(producto, datos.cantidad());

        SaldoInventario anterior = new SaldoInventario(producto.getStockActual(), producto.getCostoPromedio());
        SaldoInventario nuevo = calculadoraPara(datos.tipo())
                .calcular(anterior, datos.cantidad(), datos.costoUnitario());

        producto.setStockActual(nuevo.stock());
        producto.setCostoPromedio(nuevo.costoPromedio());
        productoRepository.save(producto);

        MovimientoInventario movimiento = new MovimientoInventario();
        movimiento.setProducto(producto);
        movimiento.setTipo(datos.tipo());
        movimiento.setCantidad(datos.cantidad());
        movimiento.setCostoUnitario(datos.costoUnitario());
        movimiento.setStockAnterior(anterior.stock());
        movimiento.setStockResultante(nuevo.stock());
        movimiento.setCostoPromedioResultante(nuevo.costoPromedio());
        movimiento.setMotivo(datos.motivo());
        movimiento.setReferencia(datos.referencia());

        MovimientoInventario guardado = movimientoRepository.save(movimiento);
        return MovimientoMapper.aRespuesta(guardado, alertaStockBajo(producto));
    }

    private CalculadoraMovimiento calculadoraPara(TipoMovimiento tipo) {
        CalculadoraMovimiento calculadora = calculadoras.get(tipo);
        if (calculadora == null) {
            throw new IllegalStateException("No hay calculadora registrada para el tipo " + tipo);
        }
        return calculadora;
    }

    private void validarProductoActivo(Producto producto) {
        if (!producto.isActivo()) {
            throw new ReglaNegocioException("El producto " + producto.getCodigo()
                    + " está inactivo y no admite movimientos");
        }
    }

    /** Un martillo se vende por unidades enteras; el cable, por metros con decimales. */
    private void validarCantidad(Producto producto, BigDecimal cantidad) {
        boolean esEntera = cantidad.stripTrailingZeros().scale() <= 0;
        if (!producto.getUnidadMedida().admiteDecimales() && !esEntera) {
            throw new ReglaNegocioException("El producto " + producto.getCodigo() + " se maneja en "
                    + producto.getUnidadMedida() + " y no admite cantidades decimales");
        }
    }

    private void validarRangoFechas(LocalDate desde, LocalDate hasta) {
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new ReglaNegocioException("La fecha 'desde' (" + desde + ") no puede ser posterior a 'hasta' ("
                    + hasta + ")");
        }
    }

    private static BigDecimal sumar(List<KardexLineaResponse> lineas,
                                    Function<KardexLineaResponse, BigDecimal> campo) {
        return lineas.stream().map(campo).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private String alertaStockBajo(Producto producto) {
        if (!producto.tieneStockBajo()) {
            return null;
        }
        return "Stock bajo: quedan " + producto.getStockActual().stripTrailingZeros().toPlainString()
                + " y el mínimo es " + producto.getStockMinimo().stripTrailingZeros().toPlainString();
    }

    /** Datos que comparten los tres tipos de movimiento. */
    private record DatosMovimiento(Long productoId, TipoMovimiento tipo, BigDecimal cantidad,
                                   BigDecimal costoUnitario, String motivo, String referencia) {
    }
}
