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

/**
 * Gabarito completo dos exercícios práticos de Selenium WebDriver da Aula 07 ({@code simulador-pedido.html}).
 *
 * <p>Usa o modo {@code --headless=new} habilitado por padrão para execução rápida e compatível com pipelines CI/CD.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DisplayName("Aula 07 - Testes de Interface com Selenium (Simulador de Pedido - Gabarito)")
class SimuladorPedidoSeleniumTest {

    @LocalServerPort
    private int porta;

    private WebDriver driver;
    private SimuladorPedidoPage simuladorPage;

    @BeforeEach
    void setUp() {
        ChromeOptions options = new ChromeOptions();
        // Execução em segundo plano sem abrir janela gráfica (padrão ideal para mvn test e GitHub Actions)
        options.addArguments("--headless=new");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments("--window-size=1280,800");

        driver = new ChromeDriver(options);
        simuladorPage = new SimuladorPedidoPage(driver);
        simuladorPage.abrir(porta);
    }

    @AfterEach
    void tearDown() {
        // Fecha o navegador e encerra o chromedriver após cada cenário para manter isolamento total
        if (driver != null) {
            driver.quit();
        }
    }

    @Test
    @DisplayName("Exercício 1 - Deve finalizar pedido simples sem desconto e exibir valor total de R$ 5000.00")
    void deveFinalizarPedidoSimplesComSucesso() {
        // Produto "2500" (Monitor Ultrawide R$ 2500.00) * 2 unidades = R$ 5000.00 (sem cupom, não VIP)
        simuladorPage.preencherPedido("cliente@ada.tech", "2500", 2, "", false);

        // Os métodos de leitura aguardam o painel assíncrono via WebDriverWait internamente
        assertEquals("cliente@ada.tech", simuladorPage.obterClienteDoResumo());
        assertEquals("0.00", simuladorPage.obterDescontoDoResumo());
        assertEquals("5000.00", simuladorPage.obterValorFinalDoResumo());
    }

    @Test
    @DisplayName("Exercício 2a - Deve acumular cupom ADA10 (10%) com checkbox Cliente VIP (+5%) totalizando 15% de desconto")
    void deveAplicarCupomAda10MaisBonusVipNaInterface() {
        // Produto "1000" (Cadeira R$ 1000.00) * 2 = R$ 2000.00 | 15% desconto = R$ 300.00 | Final = R$ 1700.00
        simuladorPage.preencherPedido("vip@ada.tech", "1000", 2, "ada10", true);

        assertEquals("vip@ada.tech", simuladorPage.obterClienteDoResumo());
        assertEquals("300.00", simuladorPage.obterDescontoDoResumo());
        assertEquals("1700.00", simuladorPage.obterValorFinalDoResumo());
    }

    @Test
    @DisplayName("Exercício 2b - Deve exibir mensagem de erro na interface quando o cupom informado for inválido")
    void deveExibirAlertaDeErroParaCupomInexistente() {
        simuladorPage.preencherPedido("cliente@ada.tech", "300", 1, "CUPOM-FALSO", false);

        String mensagemErro = simuladorPage.aguardarMensagemDeErro();
        assertEquals("Cupom inválido ou expirado: CUPOM-FALSO", mensagemErro);
    }

    @Test
    @DisplayName("Exercício 2c - Deve exibir mensagem de erro quando o e-mail for inválido ou quantidade exceder o limite")
    void deveExibirAlertaDeErroParaEmailInvalidoOuQuantidadeAcimaDeDez() {
        // Validação 1: e-mail vazio
        simuladorPage.preencherPedido("", "300", 1, "", false);
        assertEquals("Informe um e-mail válido para o cliente.", simuladorPage.aguardarMensagemDeErro());

        // Validação 2: quantidade acima do teto permitido (10 unidades)
        simuladorPage.preencherPedido("cliente@ada.tech", "300", 15, "", false);
        assertEquals("A quantidade deve estar entre 1 e 10 unidades.", simuladorPage.aguardarMensagemDeErro());
    }
}
