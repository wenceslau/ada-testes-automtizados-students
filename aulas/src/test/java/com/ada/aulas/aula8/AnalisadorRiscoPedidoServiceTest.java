package com.ada.aulas.aula8;

import com.ada.aulas.aula08.AnalisadorRiscoPedidoService;
import com.ada.aulas.aula08.NivelRiscoPedido;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Suíte completa de testes unitários para {@link AnalisadorRiscoPedidoService} (Live Coding - Aula 08).
 *
 * <p><b>Dica Pedagógica para o Live Coding:</b>
 * Comente temporariamente os testes da Seção 2 ("Fechando 100% dos Branches / Losangos Amarelos")
 * e rode {@code mvn test} para mostrar aos alunos no relatório {@code target/site/jacoco/index.html}
 * como uma linha pode estar verde mas com um <b>losango amarelo</b> (branch parcialmente coberto).
 * Em seguida, descomente os testes e gere o relatório novamente para ver os losangos ficarem 100% verdes!
 */
@DisplayName("Aula 08 - Cobertura de Testes com JaCoCo (AnalisadorRiscoPedidoService)")
class AnalisadorRiscoPedidoServiceTest {

    private AnalisadorRiscoPedidoService service;

    @BeforeEach
    void setUp() {
        service = new AnalisadorRiscoPedidoService();
    }

    // =========================================================================
    // SEÇÃO 1: Caminhos Principais (Garantem Cobertura de Linhas, mas deixam Branches parciais)
    // =========================================================================

    @Test
    @DisplayName("Deve classificar como BAIXO quando pedido nacional for de baixo valor, cliente recorrente e sem chargeback")
    void deveClassificarComoRiscoBaixoNoCenarioPadrao() {
        NivelRiscoPedido resultado = service.classificarRisco(500.0, false, false, 0);
        assertEquals(NivelRiscoPedido.BAIXO, resultado);
    }

    @Test
    @DisplayName("Deve classificar como BLOQUEADO quando cliente possuir 2 ou mais chargebacks no histórico")
    void deveClassificarComoBloqueadoQuandoTiverDoisOuMaisChargebacks() {
        NivelRiscoPedido resultado = service.classificarRisco(200.0, false, false, 2);
        assertEquals(NivelRiscoPedido.BLOQUEADO, resultado);
    }

    @Test
    @DisplayName("Deve classificar como ALTO quando cliente for novo e pedido for a partir de R$ 3.000,00")
    void deveClassificarComoAltoQuandoClienteNovoComValorElevado() {
        NivelRiscoPedido resultado = service.classificarRisco(3500.0, true, false, 0);
        assertEquals(NivelRiscoPedido.ALTO, resultado);
    }

    @Test
    @DisplayName("Deve classificar como MODERADO quando compra for internacional de valor até R$ 10.000,00")
    void deveClassificarComoModeradoQuandoCompraInternacionalDeValorNormal() {
        NivelRiscoPedido resultado = service.classificarRisco(800.0, false, true, 0);
        assertEquals(NivelRiscoPedido.MODERADO, resultado);
    }

    // =========================================================================
    // SEÇÃO 2: Fechando 100% de Branch Coverage (Eliminando os Losangos Amarelos do JaCoCo)
    // =========================================================================

    @Test
    @DisplayName("Deve classificar como BLOQUEADO quando compra for internacional acima de R$ 10.000,00 mesmo sem chargebacks")
    void deveClassificarComoBloqueadoQuandoCompraInternacionalAcimaDeDezMil() {
        NivelRiscoPedido resultado = service.classificarRisco(12000.0, false, true, 0);
        assertEquals(NivelRiscoPedido.BLOQUEADO, resultado);
    }

    @Test
    @DisplayName("Deve classificar como ALTO quando cliente tiver exatamente 1 chargeback, mesmo sendo cliente antigo e valor baixo")
    void deveClassificarComoAltoQuandoTiverUmChargebackPrevio() {
        NivelRiscoPedido resultado = service.classificarRisco(300.0, false, false, 1);
        assertEquals(NivelRiscoPedido.ALTO, resultado);
    }

    @Test
    @DisplayName("Deve classificar como BAIXO quando cliente for novo mas o valor do pedido for abaixo de R$ 1.500,00")
    void deveClassificarComoBaixoQuandoClienteNovoComValorBaixo() {
        // Cobre o ramo onde clienteNovo == true, mas valorPedido < 3000.0 no 'if (clienteNovo && valorPedido >= 3000.0)'
        NivelRiscoPedido resultado = service.classificarRisco(400.0, true, false, 0);
        assertEquals(NivelRiscoPedido.BAIXO, resultado);
    }

    @Test
    @DisplayName("Deve classificar como MODERADO quando pedido nacional for a partir de R$ 1.500,00 para cliente recorrente")
    void deveClassificarComoModeradoQuandoPedidoNacionalAcimaDeMilEQuinhentos() {
        // Cobre o segundo operando do 'if (compraInternacional || valorPedido >= 1500.0)'
        NivelRiscoPedido resultado = service.classificarRisco(1800.0, false, false, 0);
        assertEquals(NivelRiscoPedido.MODERADO, resultado);
    }

    // =========================================================================
    // SEÇÃO 3: Guard Clauses / Validações de Exceção e Revisão Humana
    // =========================================================================

    @Test
    @DisplayName("Deve lançar IllegalArgumentException quando valor do pedido for zero ou negativo")
    void deveLancarExcecaoQuandoValorPedidoForInvalido() {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> service.classificarRisco(0.0, false, false, 0)
        );
        assertEquals("O valor do pedido deve ser maior que zero.", ex.getMessage());
    }

    @Test
    @DisplayName("Deve lançar IllegalArgumentException quando histórico de chargebacks for negativo")
    void deveLancarExcecaoQuandoHistoricoChargebacksForNegativo() {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> service.classificarRisco(500.0, false, false, -1)
        );
        assertEquals("O histórico de chargebacks não pode ser negativo.", ex.getMessage());
    }

    @Test
    @DisplayName("Deve exigir revisão humana apenas para níveis de risco ALTO e BLOQUEADO")
    void deveAvaliarCorretamenteNecessidadeDeRevisaoHumana() {
        assertTrue(service.exigeRevisaoHumana(NivelRiscoPedido.ALTO));
        assertTrue(service.exigeRevisaoHumana(NivelRiscoPedido.BLOQUEADO));
        assertFalse(service.exigeRevisaoHumana(NivelRiscoPedido.MODERADO));
        assertFalse(service.exigeRevisaoHumana(NivelRiscoPedido.BAIXO));
    }

    @Test
    @DisplayName("Deve lançar IllegalArgumentException quando nível informado para revisão humana for nulo")
    void deveLancarExcecaoQuandoNivelParaRevisaoHumanaForNulo() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.exigeRevisaoHumana(null)
        );
    }
}
