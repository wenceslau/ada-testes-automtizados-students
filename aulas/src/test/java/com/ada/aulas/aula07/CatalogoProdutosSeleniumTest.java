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

/**
 * Suíte de testes de interface Web com Selenium WebDriver 4 para {@code catalogo.html}.
 *
 * <p><b>Pontos-chave para explicar à turma passo a passo:</b>
 * <ol>
 *     <li><b>{@code WebEnvironment.RANDOM_PORT}:</b> Diferente do {@code MockMvc} (Aulas 03 e 06), o navegador Chrome
 *         precisa de um servidor HTTP real escutando em uma porta TCP. {@code RANDOM_PORT} escolhe uma porta livre
 *         automaticamente para evitar conflito com a porta 8080;</li>
 *     <li><b>{@code @LocalServerPort}:</b> Injeta o número exato da porta escolhida pelo Spring Boot;</li>
 *     <li><b>Selenium Manager (Selenium 4.6+):</b> Não precisamos baixar {@code chromedriver.exe} manualmente —
 *         o próprio {@code new ChromeDriver(options)} detecta o Chrome da máquina e gerencia o driver;</li>
 *     <li><b>Isolamento com {@code @BeforeEach} / {@code @AfterEach}:</b> Cada teste abre uma sessão limpa e
 *         sempre chama {@code driver.quit()} ao final para não deixar processos "zumbis" do Chrome na memória.</li>
 * </ol>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DisplayName("Aula 07 - Testes de Interface Web com Selenium (Catálogo de Produtos)")
class CatalogoProdutosSeleniumTest {

    // Porta aleatória atribuída ao Tomcat embutido durante a execução desta suíte
    @LocalServerPort
    private int porta;

    private WebDriver driver;
    private CatalogoPage catalogoPage;

    @BeforeEach
    void setUp() {
        ChromeOptions options = new ChromeOptions();

        // Modo Headless ('--headless=new'): executa o motor real do Chrome (HTML/CSS/JS) sem abrir janela gráfica.
        // - Em CI/CD (GitHub Actions / Docker Linux), manter DESCOMENTADO (obrigatório sem monitor/X11);
        // - Em aula ao vivo, deixar COMENTADO (ou usar Breakpoint no Debug F8) para a turma ver o Chrome digitando sozinho!
        //options.addArguments("--headless=new");

        // Flags padrão de estabilidade para rodar Chrome com segurança em containers Linux/CI
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");

        // Fixa resolução desktop (1280x800) para evitar que menus responsivos escondam botões no modo headless
        options.addArguments("--window-size=1280,800");

        // Instancia o navegador real controlado via protocolo W3C WebDriver (Selenium Manager cuida do driver)
        driver = new ChromeDriver(options);

        // Cria o Page Object injetando o WebDriver e abre http://localhost:<porta>/catalogo.html
        catalogoPage = new CatalogoPage(driver);
        catalogoPage.abrir(porta);
    }

    @AfterEach
    void tearDown() {
        // IMPORTANTE: Sempre usar driver.quit() (encerra o navegador e o processo chromedriver por completo),
        // e NÃO apenas driver.close() (que fecha só a aba atual e pode vazar memória!).
        if (driver != null) {
            driver.quit();
        }
    }

    @Test
    @DisplayName("Deve exibir a página inicial do catálogo com 1 produto padrão na tabela")
    void deveCarregarPaginaInicialComProdutoPadrao() {
        // Valida o <title> da aba do navegador e o estado inicial da tabela HTML
        assertEquals("Catálogo de Produtos — Ada E-Commerce", driver.getTitle());
        assertEquals(1, catalogoPage.contarProdutosNaTabela());
        assertTrue(catalogoPage.tabelaContemSku("MON-27"));
    }

    @Test
    @DisplayName("Deve cadastrar um novo produto pelo formulário, exibir alerta de sucesso e adicionar linha na tabela")
    void deveCadastrarNovoProdutoPelaInterfaceWeb() {
        // 1. Arrange & 2. Act — Repare na legibilidade graças ao Page Object (zero By.id() aqui!)
        // O SKU em minúsculo ("note-001") testa também se o JS normalizou para maiúsculo ("NOTE-001").
        catalogoPage.cadastrarProduto("Notebook Gamer", "note-001", "4500.00", "10");

        // 3. Assert — Aguarda o processamento assíncrono de 200ms via WebDriverWait dentro do Page Object
        String mensagem = catalogoPage.aguardarMensagemSucesso();
        assertEquals("Produto NOTE-001 cadastrado com sucesso!", mensagem);

        // Confirma que o DOM da tabela foi atualizado com a nova linha
        assertTrue(catalogoPage.tabelaContemSku("NOTE-001"));
        assertEquals(2, catalogoPage.contarProdutosNaTabela());
    }

    @Test
    @DisplayName("Deve exibir alerta de erro vermelho quando tentar cadastrar produto com preço inválido")
    void deveExibirErroQuandoPrecoForZeroOuNegativo() {
        // Act — Submete preço 0 (inválido)
        catalogoPage.cadastrarProduto("Teclado Mecânico", "TEC-01", "0", "5");

        // Assert — Confirma a mensagem no elemento role="alert" e garante que nenhuma linha foi adicionada à tabela
        String erro = catalogoPage.aguardarMensagemErro();
        assertEquals("O preço deve ser maior que zero.", erro);
        assertEquals(1, catalogoPage.contarProdutosNaTabela());
    }

    @Test
    @DisplayName("Deve exibir alerta de erro quando tentar submeter o formulário com nome ou SKU em branco")
    void deveExibirErroQuandoCamposObrigatoriosEstiveremVazios()        {
        // Act — Submete campos obrigatórios vazios
        catalogoPage.cadastrarProduto("", "", "150.00", "5");

        // Assert — Valida o bloqueio visual e que a tabela continua com apenas o 1 produto inicial
        String erro = catalogoPage.aguardarMensagemErro();
        assertEquals("Nome e SKU são obrigatórios.", erro);
        assertEquals(1, catalogoPage.contarProdutosNaTabela());
    }
}
