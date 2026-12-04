package com.ferreteria.inventario.repository;

import com.ferreteria.inventario.dto.movimiento.FiltroMovimientos;
import com.ferreteria.inventario.entity.MovimientoInventario;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

/**
 * Construye la consulta de movimientos solo con los filtros que llegaron.
 * Evita escribir una consulta distinta por cada combinación de filtros.
 */
public final class MovimientoSpecifications {

    private MovimientoSpecifications() {
    }

    public static Specification<MovimientoInventario> con(FiltroMovimientos filtro) {
        return (root, query, cb) -> {
            List<Predicate> condiciones = new ArrayList<>();
            if (filtro.productoId() != null) {
                condiciones.add(cb.equal(root.get("producto").get("id"), filtro.productoId()));
            }
            if (filtro.tipo() != null) {
                condiciones.add(cb.equal(root.get("tipo"), filtro.tipo()));
            }
            if (filtro.desde() != null) {
                condiciones.add(cb.greaterThanOrEqualTo(root.<LocalDateTime>get("fecha"),
                        filtro.desde().atStartOfDay()));
            }
            if (filtro.hasta() != null) {
                // "hasta" incluye todo ese día: fecha < día siguiente a las 00:00
                condiciones.add(cb.lessThan(root.<LocalDateTime>get("fecha"),
                        filtro.hasta().plusDays(1).atStartOfDay()));
            }
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
    }
}
