package com.ada.aulas.aula07;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DisplayName("Aula 07 - Testes de Interface com Selenium (Simulador de Pedido - Gabarito)")
class SimuladorPedidoSeleniumTest {

    @BeforeEach
    void setUp() {

    }

    @AfterEach
    void tearDown() {

    }

    @Test
    @DisplayName("Exercício 1 - Deve finalizar pedido simples sem desconto e exibir valor total de R$ 5000.00")
    void deveFinalizarPedidoSimplesComSucesso() {
    }

    @Test
    @DisplayName("Exercício 2a - Deve acumular cupom ADA10 (10%) com checkbox Cliente VIP (+5%) totalizando 15% de desconto")
    void deveAplicarCupomAda10MaisBonusVipNaInterface() {

    }

    @Test
    @DisplayName("Exercício 2b - Deve exibir mensagem de erro na interface quando o cupom informado for inválido")
    void deveExibirAlertaDeErroParaCupomInexistente() {

    }

    @Test
    @DisplayName("Exercício 2c - Deve exibir mensagem de erro quando o e-mail for inválido ou quantidade exceder o limite")
    void deveExibirAlertaDeErroParaEmailInvalidoOuQuantidadeAcimaDeDez() {

    }
}
