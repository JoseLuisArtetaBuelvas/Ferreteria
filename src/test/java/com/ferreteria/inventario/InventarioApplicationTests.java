package com.ferreteria.inventario;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Verifica que el contexto de Spring arranca: las migraciones de Flyway se aplican
 * y Hibernate valida que las entidades coinciden con las tablas.
 */
@SpringBootTest
class InventarioApplicationTests {

    @Test
    void contextLoads() {
    }
}
