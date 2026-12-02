package com.ferreteria.inventario.entity;

/**
 * Unidad en la que se vende y se cuenta un producto.
 * Las unidades contables (UNIDAD, CAJA, PAQUETE, ROLLO) solo admiten cantidades enteras;
 * las de medida (METRO, KILOGRAMO, LITRO, GALON) admiten decimales, por ejemplo 2.5 metros de cable.
 */
public enum UnidadMedida {
    UNIDAD(false),
    METRO(true),
    KILOGRAMO(true),
    LITRO(true),
    GALON(true),
    CAJA(false),
    PAQUETE(false),
    ROLLO(false);

    private final boolean admiteDecimales;

    UnidadMedida(boolean admiteDecimales) {
        this.admiteDecimales = admiteDecimales;
    }

    public boolean admiteDecimales() {
        return admiteDecimales;
    }
}
