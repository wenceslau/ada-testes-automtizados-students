# Aula 07 — Testes de Interface Web com Selenium WebDriver

> **Módulo:** Testes Automatizados  
> **Objetivo da aula:** Compreender o papel dos testes de interface Web (UI / End-to-End) no topo da Pirâmide de Testes, automatizar interações reais de navegador com **Selenium WebDriver 4** e **JUnit 5** em uma aplicação **Spring Boot**, utilizar esperas explícitas (`WebDriverWait`) para elementos assíncronos e estruturar testes sustentáveis com o padrão **Page Object Model (POM)**.

---

## 1. Estudo de Caso: O Topo da Pirâmide de Testes

Ao longo das aulas anteriores, subimos degrau por degrau na **Pirâmide de Testes**:

```
          /\
         /  \         Testes E2E / Interface Web (Selenium) -> Aula 07
        /----\        (Poucos: mais lentos, validam jornadas visuais no navegador)
       /      \
      /--------\      Testes de Integração (@SpringBootTest + H2) -> Aula 06
     /          \     (Quantidade moderada: validam HTTP + Service + Banco)
    /------------\    Testes de Fatia Web (@WebMvcTest + MockMvc) -> Aula 03
   /              \   (Rápidos: validam rotas, JSON e status HTTP)
  /----------------\  Testes Unitários (JUnit 5 + Mockito + TDD) -> Aulas 01, 02, 04, 05
 /__________________\ (Base sólida: dezenas/centenas de testes em milissegundos)
```

### 1.1. Por que testar a interface Web se já testamos a API e o Banco?

Mesmo quando todos os testes unitários e de integração do backend passam (`100% Green`), o usuário final interage com a aplicação através de um **navegador Web** (HTML, CSS e JavaScript). Problemas reais ainda podem acontecer na camada visual:

- Um botão de *"Cadastrar"* ou *"Calcular"* pode estar desabilitado ou sem o evento `submit` conectado;
- Uma validação de formulário pode esconder a mensagem de erro ou não exibir o alerta visual (`role="alert"`);
- Uma alteração de JavaScript pode calcular ou renderizar um valor formatado incorretamente na tabela ou no resumo do pedido;
- Um campo `<select>` ou `<input type="checkbox">` pode não enviar o valor esperado na ação do usuário.

### 1.2. Quando usar (e quando NÃO usar) Selenium WebDriver?

| Característica | Testes Unitários / Integração API | Testes de Interface Web (Selenium) |
| :--- | :--- | :--- |
| **Velocidade por teste** | Milissegundos (`5ms` a `100ms`) | Segundos (`0.5s` a `5s` por fluxo) |
| **Ambiente necessário** | Apenas JVM (ou contexto Spring) | Servidor HTTP rodando + Navegador real (Chrome/Firefox/Edge) |
| **Fragilidade** | Baixa (depende de contratos de métodos/JSON) | Maior (mudanças visuais de HTML/CSS podem quebrar seletores) |
| **O que deve testar?** | Todas as combinações de regras de negócio e casos de borda | **Fluxos críticos do usuário (*Smoke Tests* e *Happy Paths*)** e validações visuais essenciais |

> **Regra de ouro:** Não tente testar 50 variações de cálculo de imposto abrindo 50 vezes o navegador Chrome! Teste as 50 variações em milissegundos nos **Testes Unitários** (Aulas 01–05) e use o **Selenium WebDriver** para garantir que a tela abre, preenche os campos, clica no botão e exibe o resultado corretamente para o usuário.

---

## 2. Selenium WebDriver 4 com Spring Boot na Prática

O **Selenium WebDriver** é uma biblioteca padrão de mercado (especificação W3C) que permite controlar um navegador real (Google Chrome, Firefox, Edge, Safari) via código Java exatamente como um usuário faria: abrindo páginas, digitando texto em campos `<input>`, selecionando opções em `<select>`, clicando em botões e lendo textos renderizados no DOM.

### 2.1. Dependência no `pom.xml`

A partir do **Selenium 4.6+**, o **Selenium Manager** já vem embutido na biblioteca `selenium-java`, eliminando a necessidade antiga de baixar manualmente o arquivo `chromedriver.exe`:

```xml
<!-- Selenium WebDriver para Testes de Interface Web (Aula 07) -->
<dependency>
    <groupId>org.seleniumhq.selenium</groupId>
    <artifactId>selenium-java</artifactId>
    <scope>test</scope>
</dependency>
```

### 2.2. Subindo o Servidor Spring Boot em Porta Aleatória

Para que o navegador Chrome acesse nossas páginas HTML sem precisarmos iniciar a aplicação manualmente fora do teste, usamos `@SpringBootTest(webEnvironment = RANDOM_PORT)` combinado com `@LocalServerPort`:

```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CatalogoProdutosSeleniumTest {

    @LocalServerPort
    private int port;

    private WebDriver driver;
    private CatalogoPage catalogoPage;

    @BeforeEach
    void setUp() {
        ChromeOptions options = new ChromeOptions();
        // Executa sem abrir janela gráfica (ideal para execução rápida e servidores CI/CD)
        options.addArguments("--headless=new");
        options.addArguments("--window-size=1280,800");

        driver = new ChromeDriver(options);
        catalogoPage = new CatalogoPage(driver, "http://localhost:" + port);
        catalogoPage.abrir();
    }

    @AfterEach
    void tearDown() {
        if (driver != null) {
            driver.quit(); // Sempre feche o navegador após cada teste!
        }
    }
}
```

> **Dica de Aula:** Quer ver o navegador Chrome abrindo na sua tela e preenchendo os campos sozinho? Basta comentar a linha `options.addArguments("--headless=new");` e executar o teste pela IDE!

---

## 3. Localizando Elementos, Esperas Explícitas e Acessibilidade

### 3.1. Principais Comandos do WebDriver e `WebElement`

| Ação do Usuário | Código Selenium WebDriver |
| :--- | :--- |
| Abrir uma URL | `driver.get("http://localhost:" + port + "/catalogo.html");` |
| Encontrar elemento por `id` | `WebElement campo = driver.findElement(By.id("nome-produto"));` |
| Encontrar múltiplos elementos por CSS | `List<WebElement> linhas = driver.findElements(By.cssSelector("#corpo-tabela tr"));` |
| Limpar e digitar texto em `<input>` | `campo.clear(); campo.sendKeys("Monitor 27");` |
| Selecionar opção em `<select>` | `new Select(driver.findElement(By.id("produto-select"))).selectByValue("MOUSE");` |
| Clicar em botão ou checkbox | `driver.findElement(By.id("btn-adicionar")).click();` |
| Ler o texto visível de um elemento | `String texto = elemento.getText();` |
| Verificar se elemento está visível | `boolean visivel = elemento.isDisplayed();` |

### 3.2. Seletores Resilientes e Acessibilidade Web (WCAG)

Ao inspecionar uma página HTML (`src/main/resources/static/catalogo.html`), escolha seletores que **não quebrem** quando alguém mudar a cor de um botão ou a posição de uma `<div>`:

1. **Prefira `By.id("...")` ou atributos semânticos dedicados (`data-testid`):** IDs únicos ligados a `<label for="...">` tornam o formulário acessível para leitores de tela e dão ao Selenium um alvo exato e rápido.
2. **Use `By.cssSelector("...")` para estruturas de tabela ou classes de estado:** Ex.: `#corpo-tabela-produtos tr`.
3. **Evite XPaths absolutos frágeis:** Um seletor como `/html/body/div[1]/form/div[2]/input` quebra no instante em que um desenvolvedor adiciona um parágrafo no topo da página.

Além disso, reparar em atributos de acessibilidade como `role="alert"` e `aria-live="polite"` ajuda tanto pessoas que utilizam tecnologias assistivas quanto nossos testes automatizados a identificar regiões de mensagens dinâmicas de sucesso ou erro.

### 3.3. Esperas Explícitas (`WebDriverWait`) vs. `Thread.sleep()`

Em aplicações Web modernas, muitas respostas visuais não aparecem no mesmo milissegundo do clique (por exemplo, uma chamada `fetch`/AJAX ou um processamento assíncrono no JavaScript).

Na nossa página `catalogo.html`, o alerta de sucesso demora `200ms` após o clique no botão **Adicionar ao Catálogo** para ficar visível.

- **O Anti-Padrão (`Thread.sleep(3000)`):** Faz o teste ficar parado por 3 segundos inteiros mesmo que o elemento tenha aparecido em `200ms`. Em uma suíte com 50 testes, isso desperdiça minutos inteiros, além de falhar se o servidor demorar `3.1s` num dia lento.
- **A Boa Prática (`WebDriverWait` + `ExpectedConditions`):** O Selenium verifica continuamente se a condição foi atendida e prossegue **imediatamente** assim que o elemento fica visível, respeitando um tempo máximo (*timeout*):

```java
WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(5));
WebElement alerta = wait.until(
        ExpectedConditions.visibilityOfElementLocated(By.id("alerta-mensagem"))
);
```

---

## 4. Padrão Page Object Model (POM)

Se espalharmos dezenas de chamadas `driver.findElement(By.id("..."))` diretamente dentro dos métodos `@Test`, qualquer mudança de `id` no HTML exigirá editar 15 testes diferentes.

O padrão **Page Object Model (POM)** resolve isso encapsulando a estrutura HTML de cada página em uma classe Java dedicada:

- **O Page Object (`CatalogoPage`)** sabe **COMO** interagir com a tela (quais são os `By.id`, como preencher os inputs, clicar no botão e esperar o alerta).
- **A Classe de Teste (`CatalogoProdutosSeleniumTest`)** descreve **O QUE** está sendo testado (a intenção de negócio e as asserções `assertEquals`/`assertTrue`).

### Exemplo Implementado em Aula (`CatalogoPage.java`)

Arquivo: `src/test/java/com/ada/demo/aula07/CatalogoPage.java`

```java
public class CatalogoPage {

    private final WebDriver driver;
    private final WebDriverWait wait;
    private final String urlBase;

    // Seletores centralizados em um único lugar
    private static final By INPUT_NOME = By.id("nome-produto");
    private static final By INPUT_PRECO = By.id("preco-produto");
    private static final By INPUT_ESTOQUE = By.id("estoque-produto");
    private static final By BOTAO_ADICIONAR = By.id("btn-adicionar");
    private static final By ALERTA_MENSAGEM = By.id("alerta-mensagem");
    private static final By LINHAS_TABELA = By.cssSelector("#corpo-tabela-produtos tr");
    private static final By CONTADOR_PRODUTOS = By.id("total-produtos");

    public CatalogoPage(WebDriver driver, String urlBase) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(5));
        this.urlBase = urlBase;
    }

    public void abrir() {
        driver.get(urlBase + "/catalogo.html");
    }

    public void cadastrarProduto(String nome, String preco, String estoque) {
        preencherCampo(INPUT_NOME, nome);
        preencherCampo(INPUT_PRECO, preco);
        preencherCampo(INPUT_ESTOQUE, estoque);
        driver.findElement(BOTAO_ADICIONAR).click();
    }

    public String aguardarMensagemAlerta() {
        WebElement alerta = wait.until(ExpectedConditions.visibilityOfElementLocated(ALERTA_MENSAGEM));
        return alerta.getText();
    }
    // ... demais métodos de consulta da tabela
}
```

Veja como o teste em `CatalogoProdutosSeleniumTest.java` fica limpo, legível e expressivo:

```java
@Test
@DisplayName("Deve cadastrar novo produto pelo formulário e exibir na tabela com mensagem de sucesso")
void deveCadastrarNovoProdutoPeloFormulario() {
    // Act — interage com a página através do Page Object
    catalogoPage.cadastrarProduto("Monitor Ultrawide 29", "1299.90", "8");

    // Assert — aguarda mensagem assíncrona (WebDriverWait) e confere atualização do DOM
    String mensagem = catalogoPage.aguardarMensagemAlerta();
    assertEquals("Produto \"Monitor Ultrawide 29\" adicionado com sucesso!", mensagem);
    assertEquals("sucesso", catalogoPage.obterTipoAlerta());

    assertEquals(4, catalogoPage.obterQuantidadeProdutosNaTabela());
    assertTrue(catalogoPage.obterTextoUltimaLinhaTabela().contains("Monitor Ultrawide 29"));
}
```

---

## 5. Além do Selenium: O Ecossistema Moderno de Testes de Interface

O **Selenium WebDriver** é o padrão histórico W3C e continua extremamente presente em grandes empresas (especialmente no ecossistema **Java / Spring Boot**). Porém, no mercado atual existem outras ferramentas importantes que todo desenvolvedor precisa conhecer para saber escolher a melhor opção em cada projeto:

| Ferramenta | Linguagens Suportadas | Como funciona nos bastidores | Principal Diferencial | Principal Trade-off |
| :--- | :--- | :--- | :--- | :--- |
| **Selenium WebDriver** | **Java**, Python, C#, JS, Ruby | Protocolo **W3C WebDriver** via drivers (`chromedriver`) | Maior adoção corporativa, padrão W3C e compatível com **Appium** (mobile) | Exige `WebDriverWait` explícito; API mais verbosa |
| **Playwright** *(Microsoft)* | **Java**, TypeScript/JS, Python, .NET | **WebSocket persistente** direto com Chromium, Firefox e WebKit | **Auto-waiting nativo** (menos *flaky tests*), *Browser Contexts* paralelos, **Trace Viewer**, interceptação de rede e seletores acessíveis (`getByRole`, `getByLabel`) | Mais recente em sistemas legados, mas em rápida adoção |
| **Cypress** | **JavaScript / TypeScript** *(sem Java)* | Executa **dentro do navegador** junto ao código da SPA | Experiência visual excelente para times Frontend (Angular/React) com *time-travel* | **Sem suporte a Java**; fluxos com múltiplas abas ou múltiplos domínios (SSO) são mais restritos |
| **Selenide** | **Java** *(wrapper sobre Selenium)* | Biblioteca fluente construída **sobre o Selenium WebDriver** | Código Java muito mais enxuto (`$("#btn").click()`), **auto-waiting** embutido e screenshots automáticos em falhas | Continua dependente da arquitetura WebDriver por baixo |

### 5.1. Destaque para o **Playwright** (incluindo Java + Acessibilidade)

Criado pela Microsoft (pela equipe original do *Puppeteer* do Google), o **Playwright** ganhou enorme destaque por resolver duas grandes dores históricas dos testes E2E:

1. **Auto-Waiting Automático:** Antes de clicar ou digitar, o Playwright verifica automaticamente se o elemento existe no DOM, está visível, está habilitado e não está sendo coberto por outro componente — reduzindo drasticamente testes intermitentes (*Flaky Tests*).
2. **SDK Oficial em Java e Seletores Orientados à Acessibilidade:** Ele funciona diretamente com **JUnit 5** e incentiva localizar elementos pelo papel semântico (`ARIA role`) e `<label>`:

```java
// Exemplo ilustrativo em Playwright (Java)
page.getByLabel("Nome do Produto").fill("Notebook Gamer");
page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Cadastrar Produto")).click();
```

### 5.2. Outras Ferramentas Relacionadas no Mercado

- **Puppeteer (Google):** Biblioteca Node.js via *Chrome DevTools Protocol (CDP)*, muito usada para automação de Chrome e geração de PDFs/screenshots.
- **Appium:** Utiliza o **mesmo protocolo WebDriver do Selenium**, mas voltado para testes de aplicativos **Mobile nativos (Android e iOS)**.
- **Cucumber e Robot Framework:** Não são controladores de navegador por si só — são camadas de **BDD / *Keyword-Driven*** (*Dado / Quando / Então*) que ficam *acima* do Selenium ou do Playwright para aproximar o time de negócio (QA/PO) dos cenários de aceitação.

> **Por que aprendemos Selenium primeiro?** Porque ele ensina os pilares arquiteturais universais de testes de interface — **seletores resilientes, sincronização assíncrona, modo Headless e Page Object Model (POM)**. Com essa base sólida, migrar para **Playwright**, **Cypress** ou **Selenide** em um projeto real leva apenas algumas horas!

---

## 6. Pesquisa Individual Guiada (Parte 2 da Aula)

Durante o bloco de pesquisa individual, investigue e anote com suas palavras as respostas para as 4 questões abaixo para debatermos em grupo:

1. **Esperas no Selenium (`Thread.sleep` vs `Implicit Wait` vs `Explicit Wait`):** Qual é a diferença entre usar `Thread.sleep()`, configurar `driver.manage().timeouts().implicitlyWait(...)` e usar `WebDriverWait` com `ExpectedConditions`? Por que misturar espera implícita e explícita pode causar tempos de espera imprevisíveis?
2. **Qualidade de Seletores (`By.id` / `By.cssSelector` vs XPath Absoluto):** Por que seletores baseados em estrutura visual profunda (como `/html/body/div[2]/div/form/input[1]`) geram testes frágeis (*Flaky Tests*), e como boas práticas de HTML semântico e acessibilidade ajudam a criar seletores estáveis?
3. **Page Object Model (POM):** Quais são as principais vantagens de isolar os seletores `By` e as interações do `WebDriver` dentro de uma classe *Page Object* em vez de chamar `driver.findElement(...)` diretamente nos métodos `@Test`? Em qual classe devem ficar as asserções (`assertEquals`, `assertTrue`): no Page Object ou na classe de Teste?
4. **Execução Headless em CI/CD:** O que significa executar o navegador em modo *Headless* (`--headless=new`) e por que esse modo é indispensável quando rodamos a suíte de testes dentro de containers Docker ou pipelines do GitHub Actions / GitLab CI?

---

## 7. Exercícios Práticos de Fixação (Parte 3 da Aula)

Agora é a sua vez de automatizar os testes de interface Web de uma página interativa do nosso e-commerce!

### Contexto: Simulador de Checkout e Cupom (`simulador-pedido.html`)

A página estática `src/main/resources/static/simulador-pedido.html` já está pronta e disponível em `http://localhost:<porta>/simulador-pedido.html`. Ela possui os seguintes elementos HTML:

| Elemento na Tela | Seletor (`id`) | Comportamento / Regras da Página |
| :--- | :--- | :--- |
| Campo E-mail do Cliente | `email-cliente` | Obrigatório e deve conter `@` |
| Seleção de Produto (`<select>`) | `produto-select` | Valores (`value`): `NOTEBOOK` (`R$ 3500.00`), `MONITOR` (`R$ 1200.00`), `TECLADO` (`R$ 450.00`), `MOUSE` (`R$ 250.00`) |
| Campo Quantidade | `quantidade` | Número inteiro entre `1` e `10` |
| Campo Cupom de Desconto | `cupom` | Aceita vazio, `ADA10` (10% off) ou `VIP20` (20% off). Outros códigos geram erro |
| Checkbox Cliente VIP | `cliente-vip` | Se marcado, garante **Frete Grátis (`R$ 0.00`)**; caso contrário, o frete custa `R$ 25.00` (ou grátis se o valor após desconto for `>= R$ 1000.00`) |
| Botão Calcular | `btn-calcular` | Processa o pedido de forma assíncrona (`200ms`) |
| Alerta de Erro | `alerta-erro` | Exibe mensagens de validação quando há erro de preenchimento |
| Painel de Resumo | `painel-resumo` | Exibe `resumo-subtotal`, `resumo-desconto`, `resumo-frete` e `resumo-total` quando o cálculo é válido |

### Atividade: Construir `SimuladorPedidoPage` e `SimuladorPedidoSeleniumTest`

Crie (ou explore e complete) o Page Object `SimuladorPedidoPage` e a classe de testes `SimuladorPedidoSeleniumTest` no pacote `com.ada.demo.aula07` cobrindo os **4 cenários de interface** abaixo:

1. **Simulação com cupom `ADA10` e frete grátis por valor alto:**
   - Preencher e-mail `"cliente@ada.com.br"`, selecionar o produto `"MONITOR"` (`R$ 1200.00`), quantidade `"1"`, cupom `"ADA10"`, sem marcar Cliente VIP, e clicar em calcular.
   - Aguardar o painel de resumo ficar visível (`WebDriverWait`) e validar: Subtotal `R$ 1200.00`, Desconto `R$ 120.00`, Frete `R$ 0.00` e Total Final `R$ 1080.00`.
2. **Comparação de frete Normal (`R$ 25.00`) vs. Checkbox Cliente VIP (`R$ 0.00`):**
   - Simular a compra de `1` `"MOUSE"` (`R$ 250.00`) sem cupom e sem VIP → Validar Frete `R$ 25.00` e Total `R$ 275.00`.
   - Em seguida, marcar o checkbox `"cliente-vip"`, recalcular e validar que o Frete cai para `R$ 0.00` e o Total passa a ser `R$ 250.00`.
3. **Validação de erro para cupom inexistente:**
   - Tentar calcular um pedido com o cupom `"CUPOM99"`.
   - Aguardar o alerta de erro (`alerta-erro`) e validar a mensagem `"Cupom inválido. Utilize ADA10 ou VIP20."`, garantindo que o painel de resumo permanece oculto.
4. **Validação de erro para e-mail inválido:**
   - Tentar calcular um pedido com e-mail sem `@` (ex.: `"email-invalido"`).
   - Validar a mensagem `"Informe um e-mail válido para o cliente."`.

### Como executar os testes da Aula 07

```bash
mvn test -Dtest=CatalogoProdutosSeleniumTest,SimuladorPedidoSeleniumTest
```
