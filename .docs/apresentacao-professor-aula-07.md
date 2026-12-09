# Aula 07 — Testes de Interface Web com Selenium WebDriver

**Prof. Wenceslau Neto · Ada Tech · Testes Automatizados (BE-JV-011)**

---

## Slide 1 — 1. O Topo da Pirâmide: "A API Passou, Mas o Botão na Tela Não Funciona!"

> 🎬 **Imagine o cenário:** Todos os testes unitários (`Aulas 01–05`) e de integração com o banco H2 (`Aula 06`) estão **100% Verdes**! Mas quando o cliente abre o navegador Chrome para fechar a compra, o botão *"Calcular Pedido"* não dispara o evento porque um erro no JavaScript/HTML escondeu o painel de resumo!

### Onde entram os Testes de Interface Web (UI / End-to-End)?

```mermaid
flowchart TD
    TOP["🌐 TOPO: Testes de Interface Web com Selenium WebDriver (Aula 07)<br/>• Sobe o servidor Tomcat real (RANDOM_PORT) + Abre o navegador Google Chrome real!<br/>• Simula o usuário humano: digita em inputs, escolhe em selects, clica em botões e lê o DOM"]
    MID["⚙️ MEIO: Testes de Integração & Fatia Web (Aulas 03 e 06)<br/>• Testam o Backend via MockMvc (JSON/HTTP + Banco H2), sem navegador e sem HTML/JS"]
    BASE["🧱 BASE: Testes Unitários & TDD (Aulas 01, 02, 04 e 05)<br/>• Testam regras de negócio Java puras em milissegundos"]

    TOP --- MID
    MID --- BASE
```

### Regra de Ouro do Topo da Pirâmide:
- **Não use Selenium para testar 50 variações de imposto!** (Faça isso nos Testes Unitários em `20ms`).
- **Use Selenium para proteger as jornadas visuais críticas do usuário** (*Smoke Tests*, telas de cadastro, checkout e fluxos principais).

---

## Slide 2 — 1. Como o Selenium WebDriver 4 Controla o Navegador?

O **Selenium WebDriver** é uma especificação oficial **W3C** que conversa diretamente com o motor de automação nativo do navegador (Chrome, Firefox, Edge, Safari).

```mermaid
sequenceDiagram
    autonumber
    participant J as Teste JUnit 5 (CatalogoProdutosSeleniumTest)
    participant P as Page Object (CatalogoPage)
    participant W as ChromeDriver (W3C WebDriver + Selenium Manager)
    participant B as Navegador Google Chrome Real
    participant S as Spring Boot Tomcat (http://localhost:PORTA)

    J->>S: @SpringBootTest(webEnvironment = RANDOM_PORT) sobe servidor real
    J->>W: new ChromeDriver(options)
    P->>W: driver.get("http://localhost:" + porta + "/catalogo.html")
    W->>B: Abre a URL no Chrome
    B->>S: GET /catalogo.html
    S-->>B: HTML + CSS + JavaScript
    P->>W: findElement(By.id("nome-produto")).sendKeys("Notebook Gamer")
    P->>W: findElement(By.id("btn-adicionar")).click()
    Note over B: JavaScript processa o formulário (200ms)<br/>e atualiza a tabela e o banner de alerta!
    P->>W: WebDriverWait aguarda alerta ficar visível e lê getText()
    J->>J: assertEquals("Produto NOTE-001 cadastrado com sucesso!", mensagem)
```

> 💡 **Novidade do Selenium 4.6+ (*Selenium Manager*):**
> Você **não precisa mais baixar `chromedriver.exe` manualmente** na máquina! O `selenium-java` detecta a versão do seu Google Chrome automaticamente e configura o driver sozinho!

---

## Slide 3 — 2. Subindo o Spring Boot em Porta Real + Modo Visual vs. Headless

```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CatalogoProdutosSeleniumTest {

    @LocalServerPort
    private int porta; // O Spring injeta a porta real escolhida (ex.: 54321)

    private WebDriver driver;
    private CatalogoPage catalogoPage;

    @BeforeEach
    void setUp() {
        ChromeOptions options = new ChromeOptions();
        // Comente a linha abaixo para VER a janela do Chrome abrindo e digitando sozinha!
        options.addArguments("--headless=new");
        options.addArguments("--window-size=1280,800");

        driver = new ChromeDriver(options);
        catalogoPage = new CatalogoPage(driver);
        catalogoPage.abrir(porta);
    }

    @AfterEach
    void tearDown() {
        if (driver != null) {
            driver.quit(); // SEMPRE feche o processo do navegador ao final do teste!
        }
    }
}
```

###  🖥️ Modo Visual vs. Modo Headless (`--headless=new`)
- **Modo Visual (sem `--headless=new`):** Abre a janela do Chrome na sua tela — excelente para criar o teste, depurar com *Breakpoint* (F8) e demonstrar ao vivo!
- **Modo Headless (`--headless=new`):** O Chrome renderiza todo o HTML/CSS e roda o JavaScript V8 em segundo plano sem janela gráfica — indispensável para rodar rápido no **`mvn test`** e em containers **Docker / GitHub Actions**!

---

## Slide 4 — 2. Seletores Resilientes e Acessibilidade Web (WCAG)

Como o Selenium encontra os elementos na página? Através dos localizadores **`By`**:

| Estratégia de Seletor | Exemplo em Java | Nível de Resiliência |
| :--- | :--- | :--- |
| **`By.id("...")`** | `driver.findElement(By.id("nome-produto"))` | ⭐ **Excelente:** Único, rápido e imune a mudanças de layout/CSS |
| **`By.cssSelector("...")`** | `driver.findElements(By.cssSelector("#tabela-produtos tbody tr"))` | ✅ **Muito Bom:** Ideal para linhas de tabelas, listas e atributos `data-testid` |
| **`By.name("...")`** | `driver.findElement(By.name("sku"))` | ✅ **Bom:** Semântico para campos de formulário |
| **`By.xpath("/html/body/div[1]/form/div[2]/input")`** | XPath absoluto acoplado à árvore visual | ❌ **Péssimo (Flaky Test!):** Se alguém adicionar uma `<div>` no topo, o teste quebra! |

> ♿ **Conexão Direta entre Acessibilidade Web (WCAG) e Testes Automatizados:**
>
> Quando construímos um HTML acessível — com `<label for="nome-produto">`, `id` semânticos e regiões de aviso com **`role="alert"`** e **`aria-live="polite"`** — ajudamos ao mesmo tempo **usuários de leitores de tela** e tornamos nossos **testes com Selenium muito mais estáveis**!

---

## Slide 5 — 3. O Grande Vilão dos Testes Web: Assincronismo e `WebDriverWait`

> 🚨 **Por que testes de interface falham intermitentemente (*Flaky Tests*)?**
> Porque o código Java executa a próxima linha em **1 microssegundo**, mas o JavaScript ou a chamada `fetch`/AJAX do navegador pode levar **`200ms`** para exibir o resultado na tela!

### ❌ O Anti-Padrão: `Thread.sleep(3000)` vs. ✅ A Boa Prática: `WebDriverWait`

| Abordagem | Como funciona? | O que acontece na prática? |
| :--- | :--- | :--- |
| **1. Sem espera nenhuma** | Clica no botão e lê `alerta.getText()` na linha seguinte | **Falha!** O elemento ainda está oculto (`display: none`) nos primeiros `200ms` |
| **2. `Thread.sleep(3000)`** | Congela a thread do Java por 3 segundos fixos sempre | **Desperdício e Fragilidade:** Mesmo que a tela responda em `200ms`, você perde `2.8s` em cada clique (e se num dia lento demorar `3.1s`, o teste quebra!) |
| **3. `WebDriverWait` (*Explicit Wait*)** | Monitora a condição a cada fração de segundo e **continua no exato milissegundo em que o elemento fica visível** | **Rápido e Determinístico:** Se apareceu em `200ms`, segue em `200ms`; tolera até o timeout máximo (ex.: `5s`) se a máquina estiver ocupada! |

```java
WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(5));
WebElement alerta = wait.until(
        ExpectedConditions.visibilityOfElementLocated(By.id("alerta-sucesso"))
);
return alerta.getText();
```

---

## Slide 6 — 3. Interagindo com Formulários: `<input>`, `<select>` e `Checkbox`

No nosso projeto (`catalogo.html` e `simulador-pedido.html`), praticamos os 3 componentes mais comuns de qualquer sistema Web:

```java
// 1. Campo de Texto (<input type="text" / "number">) -> Sempre limpe com clear() antes de digitar!
WebElement campoNome = driver.findElement(By.id("nome"));
campoNome.clear();
campoNome.sendKeys("Notebook Gamer");

// 2. Caixa de Seleção (<select id="produto">) -> Use a classe Select do Selenium!
Select selectProduto = new Select(driver.findElement(By.id("produto")));
selectProduto.selectByValue("MONITOR"); // ou selectByVisibleText("Monitor 27 4K - R$ 1.200,00")

// 3. Checkbox (<input type="checkbox" id="cliente-vip">) -> Verifique isSelected() antes de clicar!
WebElement checkboxVip = driver.findElement(By.id("cliente-vip"));
if (checkboxVip.isSelected() != marcarComoVip) {
    checkboxVip.click();
}
```

---

## Slide 7 — 4. Padrão Arquitetural *Page Object Model (POM)*

> 🏗️ **O que acontece se espalharmos `driver.findElement(By.id("..."))` dentro de 30 métodos `@Test`?**
> Se o desenvolvedor Frontend mudar um único `id="btn-calcular"` para `id="botao-simular"`, **30 testes quebram** e você terá que editar 30 lugares!

```mermaid
flowchart LR
    subgraph TESTE["🧪 Classe de Teste (CatalogoProdutosSeleniumTest)"]
        T1["• Descreve O QUE está sendo testado (Regras de Negócio)<br/>• Contém os @Test e as asserções (assertEquals, assertTrue)<br/>• ZERO By.id() e ZERO WebDriverWait aqui!"]
    end

    subgraph POM["📄 Page Object (CatalogoPage)"]
        P1["• Sabe COMO interagir com o HTML da página<br/>• Centraliza todos os seletores (By.id, By.cssSelector)<br/>• Expõe ações de negócio: cadastrarProduto(...), aguardarMensagemSucesso()"]
    end

    subgraph HTML["🌐 Página Web (catalogo.html)"]
        H1["DOM HTML + CSS + JavaScript"]
    end

    TESTE -->|"Chama métodos expressivos"| POM
    POM -->|"Comandos Selenium WebDriver"| HTML
```

---

## Slide 8 — 4. Comparando o Teste com Page Object (`CatalogoProdutosSeleniumTest`)

Veja como o teste fica limpo quando delegamos os detalhes do HTML para a `CatalogoPage`:

```java
@Test
@DisplayName("Deve cadastrar um novo produto pelo formulário, exibir alerta de sucesso e adicionar linha na tabela")
void deveCadastrarNovoProdutoPelaInterfaceWeb() {
    // 1. Arrange & 2. Act — O Page Object encapsula os findElements, sendKeys e click!
    catalogoPage.cadastrarProduto("Notebook Gamer", "note-001", "4500.00", "10");

    // 3. Assert — A classe de teste foca 100% nas asserções de negócio!
    String mensagem = catalogoPage.aguardarMensagemSucesso();
    assertEquals("Produto NOTE-001 cadastrado com sucesso!", mensagem);

    assertTrue(catalogoPage.tabelaContemSku("NOTE-001"));
    assertEquals(2, catalogoPage.contarProdutosNaTabela());
}
```

---

## Slide 9 — 5. Além do Selenium: O Ecossistema Moderno de Testes de Interface

> 🌍 **Visão de Mercado:** *"Se eu começar um projeto novo amanhã, só existe Selenium?"* — **Não!** O Selenium consolidou o padrão W3C, mas hoje divide espaço com ferramentas modernas muito fortes:

| Ferramenta | Linguagens | Como funciona nos bastidores | Grande Diferencial | Principal Trade-off |
| :--- | :--- | :--- | :--- | :--- |
| **Selenium WebDriver** | **Java**, Python, C#, JS, Ruby | Protocolo **W3C WebDriver** via drivers (`chromedriver`) | Padrão histórico corporativo, enorme ecossistema Java e base do **Appium** (mobile) | Exige `WebDriverWait` manual; API mais verbosa |
| **Playwright** *(Microsoft)* | **Java**, TypeScript/JS, Python, .NET | **WebSocket persistente** direto com Chromium, Firefox e WebKit | **Auto-waiting nativo**, *Browser Contexts* ultra-rápidos em paralelo, **Trace Viewer** (replay visual), mock de rede e seletores acessíveis (`getByRole`, `getByLabel`) | Ecossistema um pouco mais jovem em bancos legados, mas em crescimento acelerado |
| **Cypress** | **JavaScript / TypeScript** *(sem Java)* | Executa **dentro do loop do navegador** junto com o frontend | Favorito de times Angular/React; runner visual interativo (*time-travel*) e auto-waiting | **Não suporta Java**; fluxos multi-aba e SSO multi-domínio são mais complexos |
| **Selenide** | **Java** *(wrapper sobre Selenium)* | Roda **em cima do Selenium WebDriver** | Elimina verbosidade no Java (`$("#btn").click()`), traz **auto-waiting** e screenshot automático em falhas | Mantém a arquitetura subjacente do WebDriver |

### 🚀 Destaque: Por que o **Playwright** está crescendo tanto (inclusive em Java)?
- Tem SDK oficial em Java (`com.microsoft.playwright:playwright`) rodando direto no **JUnit 5**!
- Incentiva **seletores orientados à Acessibilidade (WCAG)** — exatamente como o usuário enxerga a tela:
  ```java
  page.getByLabel("Nome do Produto").fill("Notebook Gamer");
  page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Cadastrar Produto")).click();
  ```
- **Menções honrosas:** **Puppeteer** (Google, foco em Chrome/Node.js — seus criadores depois criaram o Playwright), **Appium** (mesmo protocolo WebDriver do Selenium para **Android/iOS**) e **Cucumber / Robot Framework** (camadas BDD *Dado/Quando/Então* que rodam *em cima* de Selenium ou Playwright).

> 💡 **Mensagem-Chave:** *"Quem domina os fundamentos no Selenium — seletores resilientes, esperas explícitas, modo Headless e **Page Object Model** — aprende **Playwright**, **Cypress** ou **Selenide** em uma tarde, porque a arquitetura do teste é a mesma!"*

---

## Slide 10 — 6. Dinâmica da Aula 07: Pesquisa Guiada + Mão na Massa

### 🔎 Parte 2 — Pesquisa Individual Guiada (4 Questões)
1. **Esperas no Selenium:** Qual a diferença entre `Thread.sleep()`, *Implicit Wait* e *Explicit Wait* (`WebDriverWait`)? Por que não devemos misturar espera implícita com explícita?
2. **Qualidade de Seletores:** Por que XPaths absolutos geram testes frágeis e como atributos semânticos (`id`, `data-testid`, acessibilidade) resolvem isso?
3. **Page Object Model (POM):** Quais as vantagens de manutenção do POM e onde devem ficar as asserções (`assertEquals`): no Page Object ou na classe de Teste?
4. **Execução Headless no CI/CD:** Como o modo `--headless=new` permite rodar testes de navegador dentro de pipelines Linux/Docker?

### 🛠️ Parte 3 — Exercício Prático: `SimuladorPedidoPage` e `SimuladorPedidoSeleniumTest`
- Automatizar os 4 cenários de interface da página `simulador-pedido.html`:
  1. Simulação de compra com `<select>` (`MONITOR`), cupom `ADA10` (10% off) e validação assíncrona do painel de resumo (`R$ 1080.00`, frete grátis);
  2. Comparação de frete normal (`R$ 25.00`) vs. marcação do checkbox `cliente-vip` (`R$ 0.00`) na compra de um `MOUSE`;
  3. Validação de alerta de erro para cupom inválido (`CUPOM99`) garantindo que o painel de resumo permanece oculto;
  4. Validação de alerta de erro para e-mail de cliente inválido!
