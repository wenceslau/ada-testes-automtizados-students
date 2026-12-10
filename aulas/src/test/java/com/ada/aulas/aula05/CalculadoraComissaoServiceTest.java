package com.ada.aulas.aula05;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Gabarito completo dos exercícios práticos da Aula 05 para {@link CalculadoraComissaoService}.
 */
@DisplayName("Aula 05 - Red -> Green -> Refactor: CalculadoraComissaoService (Gabarito)")
class CalculadoraComissaoServiceTest {

    private CalculadoraComissaoService calculadora;

    @BeforeEach
    void setUp() {
        calculadora = new CalculadoraComissaoService();
    }

    @Test
    @DisplayName("Deve calcular comissão base corretamente para cada nível de vendedor (3%, 5%, 7% e 10%)")
    void deveCalcularComissaoBasePorNivel() {
        assertEquals(300.0, calculadora.calcularComissao(
                new VendaMensal("Ana", NivelVendedor.JUNIOR, 10_000.0, false, 0)
        ), 0.001);

        assertEquals(500.0, calculadora.calcularComissao(
                new VendaMensal("Bruno", NivelVendedor.PLENO, 10_000.0, false, 0)
        ), 0.001);

        assertEquals(700.0, calculadora.calcularComissao(
                new VendaMensal("Carla", NivelVendedor.SENIOR, 10_000.0, false, 0)
        ), 0.001);

        assertEquals(1000.0, calculadora.calcularComissao(
                new VendaMensal("Diego", NivelVendedor.ESPECIALISTA, 10_000.0, false, 0)
        ), 0.001);
    }

    @Test
    @DisplayName("Exercício 1 (Bugfix via TDD) - Deve conceder bônus de R$ 500 quando bater meta da equipe e vender EXATAMENTE R$ 10.000,00")
    void deveConcederBonusEquipeNoLimiteExatoDeDezMilReais() {
        // Pleno (5% de 10.000 = 500) + Bônus Equipe (500) = R$ 1.000,00
        VendaMensal vendaNoLimite = new VendaMensal("Bruno", NivelVendedor.PLENO, 10_000.0, true, 1);

        double comissao = calculadora.calcularComissao(vendaNoLimite);

        assertEquals(1000.0, comissao, 0.001);
    }

    @Test
    @DisplayName("Não deve conceder bônus de equipe se o vendedor vendeu menos de R$ 10.000,00 mesmo com meta batida")
    void naoDeveConcederBonusEquipeAbaixoDeDezMilReais() {
        // Pleno (5% de 9.000 = 450) + sem bônus = R$ 450,00
        VendaMensal vendaAbaixo = new VendaMensal("Bruno", NivelVendedor.PLENO, 9_000.0, true, 0);

        assertEquals(450.0, calculadora.calcularComissao(vendaAbaixo), 0.001);
    }

    @Test
    @DisplayName("Deve somar +2% de alta performance quando o total vendido atingir ou superar R$ 50.000,00")
    void deveAdicionarDoisPorCentoDeAltaPerformanceAcimaDeCinquentaMil() {
        // Senior (7% base + 2% alta performance = 9%) sobre 50.000 = R$ 4.500,00
        VendaMensal vendaAltaPerformance = new VendaMensal("Carla", NivelVendedor.SENIOR, 50_000.0, false, 2);

        assertEquals(4500.0, calculadora.calcularComissao(vendaAltaPerformance), 0.001);
    }

    @Test
    @DisplayName("Exercício 2 (Nova Regra via TDD) - Deve aplicar penalidade de 10% quando houver mais de 5 devoluções no mês")
    void deveAplicarPenalidadeDeDezPorCentoQuandoUltrapassarCincoDevolucoes() {
        // Pleno (5% de 20.000 = 1.000). Com 6 devoluções (> 5), sofre -10% -> R$ 900,00
        VendaMensal vendaComMuitasDevolucoes = new VendaMensal("Bruno", NivelVendedor.PLENO, 20_000.0, false, 6);

        double comissao = calculadora.calcularComissao(vendaComMuitasDevolucoes);

        assertEquals(900.0, comissao, 0.001);
    }

    @Test
    @DisplayName("Não deve aplicar penalidade quando o vendedor tiver até 5 devoluções no mês (limite exato)")
    void naoDeveAplicarPenalidadeComExatamenteCincoDevolucoes() {
        VendaMensal vendaComCincoDevolucoes = new VendaMensal("Bruno", NivelVendedor.PLENO, 20_000.0, false, 5);

        assertEquals(1000.0, calculadora.calcularComissao(vendaComCincoDevolucoes), 0.001);
    }

    @Test
    @DisplayName("Deve lançar IllegalArgumentException para vendas ou devoluções negativas")
    void deveRejeitarValoresNegativos() {
        assertThrows(
                IllegalArgumentException.class,
                () -> calculadora.calcularComissao(new VendaMensal("Ana", NivelVendedor.JUNIOR, -100.0, false, 0))
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> calculadora.calcularComissao(new VendaMensal("Ana", NivelVendedor.JUNIOR, 1000.0, false, -1))
        );
    }
}
