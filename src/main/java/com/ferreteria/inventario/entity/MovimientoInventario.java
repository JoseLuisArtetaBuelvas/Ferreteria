package com.ferreteria.inventario.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Registro inmutable de una entrada, salida o ajuste de un producto.
 * El conjunto de movimientos de un producto, ordenado por fecha, forma su kardex.
 */
@Entity
@Table(name = "movimiento_inventario")
@Getter
@Setter
@NoArgsConstructor
public class MovimientoInventario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false, updatable = false)
    private Producto producto;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10, updatable = false)
    private TipoMovimiento tipo;

    /** En ENTRADA y SALIDA, las unidades movidas; en AJUSTE, la cantidad contada. */
    @Column(nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal cantidad;

    /** Costo de compra por unidad; obligatorio en las entradas. */
    @Column(name = "costo_unitario", precision = 12, scale = 2, updatable = false)
    private BigDecimal costoUnitario;

    @Column(name = "stock_anterior", nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal stockAnterior;

    @Column(name = "stock_resultante", nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal stockResultante;

    @Column(name = "costo_promedio_resultante", nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal costoPromedioResultante;

    @Column(length = 255, updatable = false)
    private String motivo;

    /** Documento de soporte: número de factura, remisión, etc. */
    @Column(length = 50, updatable = false)
    private String referencia;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime fecha;
}
