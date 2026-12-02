-- Datos de ejemplo para probar la API en Postman.
-- Los productos arrancan con stock 0: el stock solo cambia con movimientos de inventario.

INSERT INTO categoria (nombre, descripcion, activo, fecha_creacion, fecha_actualizacion) VALUES
    ('Herramientas manuales', 'Martillos, destornilladores, alicates y llaves', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('Tornillería y fijaciones', 'Tornillos, clavos, tuercas, arandelas y chazos', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('Material eléctrico', 'Cables, interruptores, tomas y bombillos', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('Pinturas', 'Pinturas, brochas, rodillos y solventes', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('Plomería', 'Tubería PVC, accesorios, llaves de paso y grifería', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO proveedor (nit, nombre, telefono, correo, direccion, activo, fecha_creacion, fecha_actualizacion) VALUES
    ('900123456-1', 'Distribuidora Ferretera del Caribe S.A.S.', '6056601234', 'ventas@ferrecaribe.example', 'Cra. 17 #25-40, Cartagena', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('800987654-3', 'Eléctricos y Pinturas La Costa Ltda.', '6053456789', 'pedidos@elecosta.example', 'Calle 30 #45-12, Barranquilla', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO producto (codigo, nombre, descripcion, unidad_medida, precio_venta, costo_promedio, stock_actual, stock_minimo,
                      activo, categoria_id, proveedor_id, version, fecha_creacion, fecha_actualizacion) VALUES
    ('HER-001', 'Martillo de uña 16 oz', 'Mango de fibra de vidrio', 'UNIDAD', 28000.00, 0, 0, 5, TRUE, 1, 1, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('TOR-001', 'Tornillo drywall 6x1"', 'Caja por 100 unidades', 'CAJA', 9500.00, 0, 0, 10, TRUE, 2, 1, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('ELE-001', 'Cable eléctrico THHN calibre 12', 'Cobre, se vende por metro', 'METRO', 3200.00, 0, 0, 100, TRUE, 3, 2, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('PIN-001', 'Pintura vinilo blanco tipo 1', 'Galón para interiores', 'GALON', 68000.00, 0, 0, 4, TRUE, 4, 2, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('PLO-001', 'Tubo PVC presión 1/2"', 'Tramo de 6 metros', 'UNIDAD', 15500.00, 0, 0, 8, TRUE, 5, 1, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
