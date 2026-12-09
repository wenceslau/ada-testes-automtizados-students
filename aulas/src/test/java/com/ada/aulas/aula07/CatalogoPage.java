package com.ada.aulas.aula07;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

/**
 * Page Object Model (POM) que encapsula os seletores HTML e as interações com {@code catalogo.html}.
 *
 * <p><b>Regra Arquitetural do POM (explicar em aula):</b>
 * <ul>
 *     <li><b>Esta classe sabe COMO interagir com a tela</b> (seletores {@code By}, digitação, clique e esperas);</li>
 *     <li><b>Nenhuma asserção ({@code assertEquals}, {@code assertTrue}) fica aqui</b> — elas pertencem à classe de teste;</li>
 *     <li>Se o time de Frontend alterar um {@code id} no HTML, ajustamos em <b>um único lugar</b> e todos os testes continuam verdes!</li>
 * </ul>
 */
public class CatalogoPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    // -------------------------------------------------------------------------
    // Seletores centralizados: preferimos By.id e atributos semânticos (data-sku)
    // em vez de XPaths absolutos (/html/body/div[1]/form/input[1]), que quebram
    // facilmente com qualquer ajuste de layout/CSS (Flaky Tests).
    // -------------------------------------------------------------------------
    private static final By INPUT_NOME = By.id("input-nome");
    private static final By INPUT_SKU = By.id("input-sku");
    private static final By INPUT_PRECO = By.id("input-preco");
    private static final By INPUT_ESTOQUE = By.id("input-estoque");
    private static final By BTN_CADASTRAR = By.id("btn-cadastrar");
    private static final By ALERTA_SUCESSO = By.id("alerta-sucesso");
    private static final By ALERTA_ERRO = By.id("alerta-erro");
    private static final By LINHAS_TABELA = By.cssSelector("#corpo-tabela tr");

    public CatalogoPage(WebDriver driver) {
        this.driver = driver;
        // Espera Explícita (Explicit Wait): define um teto máximo de 5 segundos.
        // Diferente de Thread.sleep(5000), o WebDriverWait faz polling contínuo e
        // libera a execução no exato milissegundo em que a condição é satisfeita (~200ms).
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(5));
    }

    /**
     * Navega o Chrome real até a página estática servida pelo Tomcat embutido do Spring Boot.
     */
    public void abrir(int portaServidor) {
        driver.get("http://localhost:" + portaServidor + "/catalogo.html");
    }

    /**
     * Ação de alto nível de negócio: preenche todo o formulário e submete o cadastro.
     * Repare como o teste chama apenas {@code catalogoPage.cadastrarProduto(...)} sem conhecer os IDs do HTML.
     */
    public void cadastrarProduto(String nome, String sku, String preco, String estoque) {
        preencherCampo(INPUT_NOME, nome);
        preencherCampo(INPUT_SKU, sku);
        preencherCampo(INPUT_PRECO, preco);
        preencherCampo(INPUT_ESTOQUE, estoque);
        driver.findElement(BTN_CADASTRAR).click();
    }

    /**
     * Aguarda o banner verde de sucesso aparecer na tela (o JS de catalogo.html simula 200ms de latência).
     * Dica ao vivo: se trocarmos wait.until(...) por driver.findElement(ALERTA_SUCESSO).getText() direto,
     * o Java lê antes dos 200ms e o teste falha — provando por que precisamos de WebDriverWait!
     */
    public String aguardarMensagemSucesso() {
        WebElement alerta = wait.until(ExpectedConditions.visibilityOfElementLocated(ALERTA_SUCESSO));
        return alerta.getText();
    }

    /**
     * Aguarda o alerta vermelho de validação (role="alert") ficar visível e retorna seu texto.
     */
    public String aguardarMensagemErro() {
        WebElement alerta = wait.until(ExpectedConditions.visibilityOfElementLocated(ALERTA_ERRO));
        return alerta.getText();
    }

    /**
     * Usa findElements (plural) para retornar todas as linhas <tr> atualmente renderizadas no <tbody>.
     */
    public int contarProdutosNaTabela() {
        List<WebElement> linhas = driver.findElements(LINHAS_TABELA);
        return linhas.size();
    }

    /**
     * Localiza uma linha específica pelo atributo semântico data-sku (ex.: tr[data-sku='NOTE-001']).
     * Muito mais resiliente do que buscar pela posição fixa da linha (tr:nth-child(2)).
     */
    public boolean tabelaContemSku(String skuEsperado) {
        By seletorLinhaSku = By.cssSelector("#corpo-tabela tr[data-sku='" + skuEsperado + "']");
        WebElement linha = wait.until(ExpectedConditions.visibilityOfElementLocated(seletorLinhaSku));
        return linha.isDisplayed();
    }

    /**
     * Boa prática em formulários: sempre chamar clear() antes de sendKeys()
     * para evitar concatenar o texto novo com algum valor pré-preenchido no input.
     */
    private void preencherCampo(By seletor, String valor) {
        WebElement elemento = driver.findElement(seletor);
        elemento.clear();
        if (valor != null && !valor.isEmpty()) {
            elemento.sendKeys(valor);
        }
    }
}
