package com.ferreteria.inventario.service.movimiento;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ferreteria.inventario.entity.TipoMovimiento;
import com.ferreteria.inventario.exception.ReglaNegocioException;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CalculadorasMovimientoTest {

    private static BigDecimal bd(String valor) {
        return new BigDecimal(valor);
    }

    private static SaldoInventario saldo(String stock, String costoPromedio) {
        return new SaldoInventario(bd(stock), bd(costoPromedio));
    }

    @Nested
    @DisplayName("Entrada")
    class Entrada {

        private final CalculadoraEntrada calculadora = new CalculadoraEntrada();

        @Test
        void resuelveElTipoEntrada() {
            assertThat(calculadora.tipo()).isEqualTo(TipoMovimiento.ENTRADA);
        }

        @Test
        void sumaLaCantidadYRecalculaElCostoPromedioPonderado() {
            // 10 a $20.000 + 5 a $23.000 = 15 a $21.000
            SaldoInventario resultado = calculadora.calcular(saldo("10", "20000"), bd("5"), bd("23000"));

            assertThat(resultado.stock()).isEqualByComparingTo("15");
            assertThat(resultado.costoPromedio()).isEqualByComparingTo("21000.00");
        }

        @Test
        void conStockEnCeroElCostoPromedioEsElCostoDeCompra() {
            SaldoInventario resultado = calculadora.calcular(saldo("0", "0"), bd("8"), bd("15500"));

            assertThat(resultado.stock()).isEqualByComparingTo("8");
            assertThat(resultado.costoPromedio()).isEqualByComparingTo("15500.00");
        }

        @Test
        void redondeaElCostoPromedioADosDecimales() {
            // (3 x 1000 + 1 x 1001) / 4 = 1000.25 ; (2 x 10 + 1 x 11) / 3 = 10.333... -> 10.33
            SaldoInventario resultado = calculadora.calcular(saldo("2", "10"), bd("1"), bd("11"));

            assertThat(resultado.costoPromedio()).isEqualByComparingTo("10.33");
        }

        @Test
        void aceptaCantidadesDecimales() {
            // 100 m a $2.000 + 50.5 m a $2.200 = 150.5 m a $2.067,11
            SaldoInventario resultado = calculadora.calcular(saldo("100", "2000"), bd("50.5"), bd("2200"));

            assertThat(resultado.stock()).isEqualByComparingTo("150.5");
            assertThat(resultado.costoPromedio()).isEqualByComparingTo("2067.11");
        }

        @Test
        void rechazaEntradaSinCostoUnitario() {
            assertThatThrownBy(() -> calculadora.calcular(saldo("0", "0"), bd("5"), null))
                    .isInstanceOf(ReglaNegocioException.class)
                    .hasMessageContaining("costo unitario");
        }

        @Test
        void rechazaEntradaConCostoCero() {
            assertThatThrownBy(() -> calculadora.calcular(saldo("0", "0"), bd("5"), bd("0")))
                    .isInstanceOf(ReglaNegocioException.class);
        }
    }

    @Nested
    @DisplayName("Salida")
    class Salida {

        private final CalculadoraSalida calculadora = new CalculadoraSalida();

        @Test
        void resuelveElTipoSalida() {
            assertThat(calculadora.tipo()).isEqualTo(TipoMovimiento.SALIDA);
        }

        @Test
        void restaLaCantidadYConservaElCostoPromedio() {
            SaldoInventario resultado = calculadora.calcular(saldo("15", "21000"), bd("4"), null);

            assertThat(resultado.stock()).isEqualByComparingTo("11");
            assertThat(resultado.costoPromedio()).isEqualByComparingTo("21000");
        }

        @Test
        void permiteVenderTodoElStock() {
            SaldoInventario resultado = calculadora.calcular(saldo("3", "500"), bd("3"), null);

            assertThat(resultado.stock()).isEqualByComparingTo("0");
        }

        @Test
        void rechazaSalidaMayorAlStockDisponible() {
            assertThatThrownBy(() -> calculadora.calcular(saldo("3.00", "500"), bd("5.00"), null))
                    .isInstanceOf(ReglaNegocioException.class)
                    .hasMessage("Stock insuficiente: disponible 3, solicitado 5");
        }
    }

    @Nested
    @DisplayName("Ajuste")
    class Ajuste {

        private final CalculadoraAjuste calculadora = new CalculadoraAjuste();

        @Test
        void resuelveElTipoAjuste() {
            assertThat(calculadora.tipo()).isEqualTo(TipoMovimiento.AJUSTE);
        }

        @Test
        void dejaElStockEnLaCantidadContadaHaciaAbajo() {
            SaldoInventario resultado = calculadora.calcular(saldo("10", "800"), bd("7"), null);

            assertThat(resultado.stock()).isEqualByComparingTo("7");
            assertThat(resultado.costoPromedio()).isEqualByComparingTo("800");
        }

        @Test
        void dejaElStockEnLaCantidadContadaHaciaArriba() {
            SaldoInventario resultado = calculadora.calcular(saldo("10", "800"), bd("12"), null);

            assertThat(resultado.stock()).isEqualByComparingTo("12");
        }

        @Test
        void rechazaAjusteSinDiferencia() {
            assertThatThrownBy(() -> calculadora.calcular(saldo("10.00", "800"), bd("10"), null))
                    .isInstanceOf(ReglaNegocioException.class)
                    .hasMessageContaining("no hay nada que ajustar");
        }
    }

    @Test
    void elValorDelSaldoEsStockPorCostoPromedio() {
        assertThat(saldo("15", "21000").valor()).isEqualByComparingTo("315000");
    }
}
