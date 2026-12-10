package com.ada.aulas.aula05;

import com.ada.aulas.aula02.RegraNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Suíte de testes do {@link FechamentoPedidoService} para o Live Coding da Aula 05 (Red -> Green -> Refactor).
 */
@DisplayName("Aula 05 - Ciclo Red -> Green -> Refactor (FechamentoPedidoService)")
class FechamentoPedidoServiceTest {

    private FechamentoPedidoService checkoutService;

    @BeforeEach
    void setUp() {
        checkoutService = new FechamentoPedidoService();
    }

    /*
        │ Como double usa ponto flutuante binário (IEEE 754), contas simples como 0.1 + 0.2 viram 0.30000000000000004.
        │ O terceiro parâmetro (delta, ex.: 0.001) define a margem de tolerância para não quebrar o teste por ruído de
        │ arredondamento. E lembrem-se: em sistemas financeiros reais de produção, usamos BigDecimal em vez de double!
     */

    @Test
    @DisplayName("Ciclo 1 - Deve aplicar 10% de desconto no PIX e cobrar R$ 20 de frete para pedido até 5kg abaixo de R$ 500")
    void deveCalcularCheckoutNoPixComFretePadrao() {
        // Subtotal: 200.0 | Desconto PIX (10%): 20.0 | Frete (3kg): 20.0 | Final: 200.0
        ResumoCheckout resumo = checkoutService.calcularCheckout(200.0, 3.0, false, FormaPagamento.PIX, 1);

        assertEquals(20.0, resumo.valorDesconto(), 0.001);
        assertEquals(20.0, resumo.valorFrete(), 0.001);
        assertEquals(0.0, resumo.valorAcrescimoJuros(), 0.001);
        assertEquals(200.0, resumo.valorFinal(), 0.001);
        assertEquals(200.0, resumo.valorParcela(), 0.001);
    }

    @Test
    @DisplayName("Ciclo 2 - Deve aplicar 5% de desconto no Boleto e cobrar R$ 40 de frete para pedido acima de 5kg")
    void deveCalcularCheckoutNoBoletoComFretePesado() {
        // Subtotal: 300.0 | Desconto Boleto (5%): 15.0 | Frete (8kg): 40.0 | Final: 325.0
        ResumoCheckout resumo = checkoutService.calcularCheckout(300.0, 8.0, false, FormaPagamento.BOLETO, 1);

        assertEquals(15.0, resumo.valorDesconto(), 0.001);
        assertEquals(40.0, resumo.valorFrete(), 0.001);
        assertEquals(325.0, resumo.valorFinal(), 0.001);
    }

    @Test
    @DisplayName("Ciclo 3 - Deve conceder frete grátis para compras a partir de R$ 500,00 ou para clientes VIP")
    void deveConcederFreteGratisParaComprasAcimaDeQuinhentosOuVip() {
        // Caso A: Cliente comum comprando exatamente R$ 500,00 (com 10kg)
        ResumoCheckout resumoPorValor = checkoutService.calcularCheckout(
                500.0, 10.0, false, FormaPagamento.CARTAO_AVISTA, 1
        );
        assertEquals(0.0, resumoPorValor.valorFrete(), 0.001);
        assertEquals(500.0, resumoPorValor.valorFinal(), 0.001);

        // Caso B: Cliente VIP comprando R$ 100,00 (com 10kg)
        ResumoCheckout resumoVip = checkoutService.calcularCheckout(
                100.0, 10.0, true, FormaPagamento.CARTAO_AVISTA, 1
        );
        assertEquals(0.0, resumoVip.valorFrete(), 0.001);
        assertEquals(100.0, resumoVip.valorFinal(), 0.001);
    }

    @Test
    @DisplayName("Ciclo 4 - Deve permitir parcelamento no cartão em até 6x sem juros")
    void deveParcelarEmAteSeisVezesSemJuros() {
        // Subtotal: 600.0 (frete grátis) em 6x -> 6 parcelas de R$ 100,00 sem juros
        ResumoCheckout resumo = checkoutService.calcularCheckout(
                600.0, 2.0, false, FormaPagamento.CARTAO_PARCELADO, 6
        );

        assertEquals(0.0, resumo.valorAcrescimoJuros(), 0.001);
        assertEquals(600.0, resumo.valorFinal(), 0.001);
        assertEquals(100.0, resumo.valorParcela(), 0.001);
    }

    @Test
    @DisplayName("Ciclo 5 - Deve aplicar 5% de juros no cartão parcelado de 7x até 12x")
    void deveAplicarCincoPorCentoDeJurosNoParcelamentoAcimaDeSeisVezes() {
        // Subtotal: 1000.0 (frete grátis) em 10x -> +5% juros (R$ 50,00) -> Final: 1050.0 (10x de R$ 105,00)
        ResumoCheckout resumo = checkoutService.calcularCheckout(
                1000.0, 2.0, false, FormaPagamento.CARTAO_PARCELADO, 10
        );

        assertEquals(50.0, resumo.valorAcrescimoJuros(), 0.001);
        assertEquals(1050.0, resumo.valorFinal(), 0.001);
        assertEquals(105.0, resumo.valorParcela(), 0.001);
    }

    @Test
    @DisplayName("Ciclo 6 - Deve recusar mais de 1 parcela em pagamentos à vista ou parcelamento acima de 12x")
    void deveRecusarParcelamentoInvalido() {
        // Tentativa de parcelar PIX em 2x
        assertThrows(
                RegraNegocioException.class,
                () -> checkoutService.calcularCheckout(200.0, 1.0, false, FormaPagamento.PIX, 2)
        );

        // Tentativa de parcelar Cartão em 13x
        assertThrows(
                RegraNegocioException.class,
                () -> checkoutService.calcularCheckout(200.0, 1.0, false, FormaPagamento.CARTAO_PARCELADO, 13)
        );
    }
}
