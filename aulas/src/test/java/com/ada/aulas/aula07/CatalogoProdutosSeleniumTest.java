package com.ada.aulas.aula07;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DisplayName("Aula 07 - Testes de Interface Web com Selenium (Catálogo de Produtos)")
class CatalogoProdutosSeleniumTest {


    @LocalServerPort
    private int porta;

    private WebDriver driver;
    private CatalogoPage catalogoPage;

    @BeforeEach
    void setUp() {

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments("--window-size=1280,800");


        driver = new ChromeDriver(options);

        catalogoPage = new CatalogoPage(driver);
        catalogoPage.abrir(porta);


    }

    @AfterEach
    void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }

    @Test
    @DisplayName("Deve exibir a página inicial do catálogo com 1 produto padrão na tabela")
    void deveCarregarPaginaInicialComProdutoPadrao() {
        // Validar o <title> da aba do navegador e o estado inicial da tabela HTML
        assertEquals("Catálogo de Produtos — Ada E-Commerce", driver.getTitle());
        assertEquals(1, catalogoPage.contarProdutosNaTabela());
        assertTrue(catalogoPage.tabelaContemSku("MON-27"));

    }

    @Test
    @DisplayName("Deve cadastrar um novo produto pelo formulário, exibir alerta de sucesso e adicionar linha na tabela")
    void deveCadastrarNovoProdutoPelaInterfaceWeb() {
        // 1. Arrange & 2. Act
        catalogoPage.cadastrarProduto("Teclado Mecânico", "TEC-99", "299.90", "50");

        // 3. Assert
        String mensagemSucesso = catalogoPage.aguardarMensagemSucesso();
        assertEquals("Produto TEC-99 cadastrado com sucesso!", mensagemSucesso);

        //confirmar se o novo produto foi adicionado à tabela
        assertEquals(2, catalogoPage.contarProdutosNaTabela());
        assertTrue(catalogoPage.tabelaContemSku("TEC-99"));

    }

    @Test
    @DisplayName("Deve exibir alerta de erro vermelho quando tentar cadastrar produto com preço inválido")
    void deveExibirErroQuandoPrecoForZeroOuNegativo() {
        // 1. Act — Submeter preço 0 (inválido)
        catalogoPage.cadastrarProduto("Mouse Óptico", "MOU-10", "0", "100");

        // 2. Assert —
        String mensagemErro = catalogoPage.aguardarMensagemErro();
        assertEquals("O preço deve ser maior que zero.", mensagemErro);
        assertEquals(1, catalogoPage.contarProdutosNaTabela());
    }

    @Test
    @DisplayName("Deve exibir alerta de erro quando tentar submeter o formulário com nome ou SKU em branco")
    void deveExibirErroQuandoCamposObrigatoriosEstiveremVazios() {
        // 1. Act — Submeter campos obrigatórios vazios
        catalogoPage.cadastrarProduto("", "", "150.00", "5");

        // 2. Assert
        String mensagemErro = catalogoPage.aguardarMensagemErro();
        assertEquals("Nome e SKU são obrigatórios.", mensagemErro);
        assertEquals(1, catalogoPage.contarProdutosNaTabela());
    }
}
