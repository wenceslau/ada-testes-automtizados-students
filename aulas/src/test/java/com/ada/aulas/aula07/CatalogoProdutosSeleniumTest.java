package com.ada.aulas.aula07;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DisplayName("Aula 07 - Testes de Interface Web com Selenium (Catálogo de Produtos)")
class CatalogoProdutosSeleniumTest {

    @BeforeEach
    void setUp() {

    }

    @AfterEach
    void tearDown() {
    }

    @Test
    @DisplayName("Deve exibir a página inicial do catálogo com 1 produto padrão na tabela")
    void deveCarregarPaginaInicialComProdutoPadrao() {
        // Validar o <title> da aba do navegador e o estado inicial da tabela HTML
    }

    @Test
    @DisplayName("Deve cadastrar um novo produto pelo formulário, exibir alerta de sucesso e adicionar linha na tabela")
    void deveCadastrarNovoProdutoPelaInterfaceWeb() {
        // 1. Arrange & 2. Act

        // 3. Assert

    }

    @Test
    @DisplayName("Deve exibir alerta de erro vermelho quando tentar cadastrar produto com preço inválido")
    void deveExibirErroQuandoPrecoForZeroOuNegativo() {
        // 1. Act — Submeter preço 0 (inválido)

        // 2. Assert —
    }

    @Test
    @DisplayName("Deve exibir alerta de erro quando tentar submeter o formulário com nome ou SKU em branco")
    void deveExibirErroQuandoCamposObrigatoriosEstiveremVazios() {
        // 1. Act — Submeter campos obrigatórios vazios

        // 2. Assert
    }
}
