package com.ada.aulas.aula07;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/**
 * Page Object que encapsula os elementos e ações da página {@code simulador-pedido.html}
 * (Gabarito do Exercício Prático da Aula 07).
 *
 * <p>Demonstra dois componentes muito comuns além de inputs de texto:
 * <ul>
 *     <li><b>{@link Select}:</b> Wrapper oficial do Selenium para manipular caixas {@code <select>};</li>
 *     <li><b>Checkbox defensivo:</b> Checa {@code isSelected()} antes de clicar para não desmarcar por engano.</li>
 * </ul>
 */
public class SimuladorPedidoPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    // Seletores do formulário de simulação
    private static final By INPUT_EMAIL = By.id("input-email");
    private static final By SELECT_PRODUTO = By.id("select-produto");
    private static final By INPUT_QUANTIDADE = By.id("input-quantidade");
    private static final By INPUT_CUPOM = By.id("input-cupom");
    private static final By CHECKBOX_VIP = By.id("checkbox-vip");
    private static final By BTN_FINALIZAR = By.id("btn-finalizar");

    // Seletores do painel de resumo e do alerta de erro (ambos aparecem após 200ms)
    private static final By PAINEL_RESUMO = By.id("painel-resumo");
    private static final By RESUMO_CLIENTE = By.id("resumo-cliente");
    private static final By RESUMO_DESCONTO = By.id("resumo-desconto");
    private static final By RESUMO_VALOR_FINAL = By.id("resumo-valor-final");
    private static final By ALERTA_ERRO = By.id("alerta-erro-pedido");

    public SimuladorPedidoPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(5));
    }

    public void abrir(int portaServidor) {
        driver.get("http://localhost:" + portaServidor + "/simulador-pedido.html");
    }

    /**
     * Preenche todos os campos do simulador e clica em "Finalizar Pedido".
     */
    public void preencherPedido(
            String email,
            String valorOpcaoProduto,
            int quantidade,
            String cupom,
            boolean marcarVip
    ) {
        WebElement campoEmail = driver.findElement(INPUT_EMAIL);
        campoEmail.clear();
        campoEmail.sendKeys(email);

        // Interação com <select>: a classe Select do Selenium permite escolher por value, texto visível ou índice
        Select selectProduto = new Select(driver.findElement(SELECT_PRODUTO));
        selectProduto.selectByValue(valorOpcaoProduto);

        WebElement campoQtd = driver.findElement(INPUT_QUANTIDADE);
        campoQtd.clear();
        campoQtd.sendKeys(String.valueOf(quantidade));

        WebElement campoCupom = driver.findElement(INPUT_CUPOM);
        campoCupom.clear();
        if (cupom != null && !cupom.isBlank()) {
            campoCupom.sendKeys(cupom);
        }

        // Boa prática para Checkbox: só chama click() se o estado atual for diferente do desejado
        WebElement checkVip = driver.findElement(CHECKBOX_VIP);
        if (checkVip.isSelected() != marcarVip) {
            checkVip.click();
        }

        driver.findElement(BTN_FINALIZAR).click();
    }

    /**
     * Espera explícita até o painel de resumo deixar de estar oculto (display: none -> block).
     */
    public void aguardarResumoVisivel() {
        wait.until(ExpectedConditions.visibilityOfElementLocated(PAINEL_RESUMO));
    }

    public String obterClienteDoResumo() {
        aguardarResumoVisivel();
        return driver.findElement(RESUMO_CLIENTE).getText();
    }

    public String obterDescontoDoResumo() {
        aguardarResumoVisivel();
        return driver.findElement(RESUMO_DESCONTO).getText();
    }

    public String obterValorFinalDoResumo() {
        aguardarResumoVisivel();
        return driver.findElement(RESUMO_VALOR_FINAL).getText();
    }

    public String aguardarMensagemDeErro() {
        WebElement erro = wait.until(ExpectedConditions.visibilityOfElementLocated(ALERTA_ERRO));
        return erro.getText();
    }
}
