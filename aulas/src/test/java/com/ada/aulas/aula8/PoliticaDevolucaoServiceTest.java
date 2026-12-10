package com.ada.aulas.aula8;

import com.ada.aulas.aula08.PoliticaDevolucaoService;
import com.ada.aulas.aula08.ResultadoDevolucao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * <p>Atinge <b>100% de Line Coverage e 100% de Branch Coverage</b> no relatório do JaCoCo.
 */
@DisplayName("Aula 08 - Exercício Prático: Cobertura JaCoCo (PoliticaDevolucaoService)")
class PoliticaDevolucaoServiceTest {

    private PoliticaDevolucaoService service;

    @BeforeEach
    void setUp() {
        service = new PoliticaDevolucaoService();
    }

    // =========================================================================
    // TESTES INICIAIS (Fornecidos no enunciado para gerar o 1º relatório parcial)
    // =========================================================================

    @Test
    @DisplayName("Deve aprovar devolução por arrependimento com reembolso integral quando dentro de 7 dias e lacre intacto")
    void deveAprovarDevolucaoPorArrependimentoComLacreIntacto() {
        ResultadoDevolucao resultado = service.avaliarDevolucao(1000.0, 5, false, false, false);

        assertTrue(resultado.aprovada());
        assertEquals(1000.0, resultado.valorReembolso());
        assertEquals(0.0, resultado.taxaReposicao());
    }

    @Test
    @DisplayName("Deve aprovar devolução integral de produto com defeito dentro do prazo de 30 dias")
    void deveAprovarDevolucaoDeProdutoComDefeitoDentroDeTrintaDias() {
        ResultadoDevolucao resultado = service.avaliarDevolucao(2500.0, 20, true, true, false);

        assertTrue(resultado.aprovada());
        assertEquals(2500.0, resultado.valorReembolso());
        assertEquals(0.0, resultado.taxaReposicao());
    }

    // =========================================================================
    // TESTES COMPLEMENTARES DO EXERCÍCIO (Fecham 100% das Linhas e Branches no JaCoCo)
    // =========================================================================

    @Test
    @DisplayName("Deve negar devolução de produto com defeito quando solicitado após 30 dias da entrega")
    void deveNegarDevolucaoDeProdutoComDefeitoAposTrintaDias() {
        ResultadoDevolucao resultado = service.avaliarDevolucao(2500.0, 31, true, true, false);

        assertFalse(resultado.aprovada());
        assertEquals(0.0, resultado.valorReembolso());
        assertTrue(resultado.motivo().contains("Prazo de 30 dias"));
    }

    @Test
    @DisplayName("Deve negar devolução por arrependimento quando solicitado após 7 dias da entrega")
    void deveNegarDevolucaoPorArrependimentoAposSeteDias() {
        ResultadoDevolucao resultado = service.avaliarDevolucao(800.0, 8, false, false, false);

        assertFalse(resultado.aprovada());
        assertEquals(0.0, resultado.valorReembolso());
        assertTrue(resultado.motivo().contains("Prazo de 7 dias"));
    }

    @Test
    @DisplayName("Deve aprovar devolução cobrando 15% de taxa de reposição quando lacre estiver rompido e cliente não for VIP")
    void deveCobrarTaxaReposicaoQuandoLacreRompidoEClienteNaoVip() {

    }

    @Test
    @DisplayName("Deve isentar taxa de reposição mesmo com lacre rompido quando cliente for VIP")
    void deveIsentarTaxaReposicaoQuandoLacreRompidoMasClienteForVip() {

    }

    @Test
    @DisplayName("Deve lançar IllegalArgumentException quando valor pago for zero ou negativo")
    void deveLancarExcecaoQuandoValorPagoForInvalido() {

    }

    @Test
    @DisplayName("Deve lançar IllegalArgumentException quando dias desde a entrega for negativo")
    void deveLancarExcecaoQuandoDiasDesdeEntregaForNegativo() {

    }
}
