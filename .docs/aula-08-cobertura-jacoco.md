# Aula 08 — Abrangência e Cobertura de Testes com JaCoCo

> **Módulo:** Testes Automatizados  
> **Objetivo da aula:** Compreender as métricas de cobertura de código (*Instruction*, *Line*, *Branch* e *Cyclomatic Complexity*), configurar o **JaCoCo (`jacoco-maven-plugin`)** em um projeto **Spring Boot + Maven**, interpretar relatórios visuais HTML (linhas verdes, amarelas e vermelhas), configurar *Quality Gates* (`jacoco:check`) e reconhecer a diferença entre **alta cobertura numérica** e **testes com asserções eficazes**.

---

## 1. Estudo de Caso: "Meus Testes Passaram... Mas o Que Eles Não Testaram?"

Imagine que uma equipe de e-commerce comemora porque a suíte do projeto tem **80 testes passando (`100% Green`)** no Maven. Na sexta-feira à tarde, um bug crítico em produção aprova automaticamente uma compra internacional fraudulenta de `R$ 15.000,00`.

Ao investigar o método `classificarRisco(...)`, o time descobre o motivo:

```java
// Regra de bloqueio antifraude
if (historicoChargebacks >= 2 || (compraInternacional && valorPedido > 10000.0)) {
    return NivelRiscoPedido.BLOQUEADO;
}
```

Existia um teste para `historicoChargebacks >= 2`, então **a linha do `if` e a linha do `return` foram executadas** durante o teste. Mas **ninguém escreveu um teste** para a segunda metade da condição (`compraInternacional && valorPedido > 10000.0`)! Se alguém tivesse alterado acidentalmente `> 10000.0` para `> 1000000.0`, a suíte continuaria passando.

Como descobrir, de forma visual e automatizada, **quais linhas e quais ramificações lógicas (`if`, `else`, `&&`, `||`, `switch`) nunca foram exercitadas pelos nossos testes**? É exatamente para isso que existe o **JaCoCo (*Java Code Coverage*)**.

---

## 2. Como o JaCoCo Funciona e Suas Métricas

### 2.1. Instrumentação de Bytecode (*On-the-Fly*)

O JaCoCo não altera o seu código-fonte `.java`. Durante a fase de testes do Maven:

1. O goal **`prepare-agent`** anexa um *Java Agent* (`-javaagent:...jacocoagent.jar`) à JVM que executa os testes do JUnit 5 (Surefire).
2. À medida que as classes `.class` são carregadas na memória, o agente insere pequenas sondas (*probes*) no bytecode para registrar quais instruções e quais desvios condicionais foram percorridos.
3. Ao término do `mvn test`, os dados brutos são gravados em `target/jacoco.exec` e o goal **`report`** transforma esse arquivo em um painel HTML interativo em **`target/site/jacoco/index.html`**.

```mermaid
flowchart LR
    A["mvn test"] --> B["1. jacoco:prepare-agent<br/>Anexa Java Agent na JVM"]
    B --> C["2. maven-surefire-plugin<br/>Executa testes JUnit 5 e grava target/jacoco.exec"]
    C --> D["3. jacoco:report<br/>Gera painel visual em target/site/jacoco/index.html"]
    D --> E["4. jacoco:check (Opcional)<br/>Valida meta mínima no CI/CD (Quality Gate)"]
```

### 2.2. As Métricas do Relatório JaCoCo

Ao abrir `target/site/jacoco/index.html` no navegador, você verá as seguintes colunas:

| Métrica no JaCoCo | O que ela mede? | Por que importa? |
| :--- | :--- | :--- |
| **Instructions (`Cov.`)** | Percentual de instruções de bytecode Java (`JVM instructions`) executadas. | É a menor unidade de medição do JaCoCo; independe de quebras de linha no código. |
| **Branches (`Cov.`)** | Percentual de ramificações de decisão (`if`, `else`, `switch`, operadores `&&`, `\|\|`, `?:`) avaliadas tanto para `true` quanto para `false`. | **É a métrica mais importante!** Revela condições compostas que só foram testadas pela metade. |
| **Cxty (Complexidade Ciclomática)** | Número de caminhos linearmente independentes dentro de um método ou classe (`1 + número de pontos de decisão`). | Indica o número mínimo de casos de teste necessários para cobrir todos os caminhos lógicos do método. |
| **Lines** | Quantidade de linhas do código-fonte `.java` pelas quais a execução passou. | Fácil de visualizar no editor ao lado do número da linha. |
| **Methods / Classes** | Quantidade de métodos e classes que tiveram pelo menos uma instrução executada. | Identifica métodos inteiros "esquecidos" sem nenhum teste. |

### 2.3. O Significado das Cores e dos Losangos no Código-Fonte

Quando você clica em uma classe dentro do relatório HTML do JaCoCo, cada linha recebe uma cor e as linhas com decisões (`if`/`switch`) recebem um **losango (diamante)**:

| Cor no Relatório | Em uma Linha Comum | Em um Losango de Decisão (`if` / `&&` / `\|\|`) |
| :--- | :--- | :--- |
| 🟢 **Verde** | **Linha totalmente coberta:** todas as instruções da linha foram executadas. | **100% dos Branches cobertos:** todas as decisões lógicas foram testadas para `true` e `false`. |
| 🟡 **Amarelo** | **Linha parcialmente coberta:** apenas parte da linha executou (ex.: ternário `a ? b : c`). | **Alerta de Branch Parcial!** Ex.: *"1 of 4 branches missed"* — a linha rodou, mas faltou testar uma combinação do `&&` ou `\|\|`. |
| 🔴 **Vermelho** | **Linha não coberta (`0%`):** nenhum teste passou por aquela linha. | **Nenhum ramo testado:** a execução nunca chegou naquele `if`. |

---

## 3. Configurando o JaCoCo no `pom.xml`

No nosso projeto, o `jacoco-maven-plugin` (`0.8.12`, compatível com Java 21) está configurado no `pom.xml` com três execuções:

```xml
<plugin>
    <groupId>org.jacoco</groupId>
    <artifactId>jacoco-maven-plugin</artifactId>
    <version>0.8.12</version>
    <configuration>
        <excludes>
            <!-- Exclui a classe main de inicialização do Spring Boot -->
            <exclude>com/ada/demo/Main.class</exclude>
        </excludes>
    </configuration>
    <executions>
        <!-- 1. Anexa o agente antes dos testes -->
        <execution>
            <id>prepare-agent</id>
            <goals>
                <goal>prepare-agent</goal>
            </goals>
        </execution>
        <!-- 2. Gera o relatório HTML automaticamente ao final de 'mvn test' -->
        <execution>
            <id>report</id>
            <phase>test</phase>
            <goals>
                <goal>report</goal>
            </goals>
        </execution>
        <!-- 3. Quality Gate: valida cobertura mínima de 80% de linhas e branches -->
        <execution>
            <id>check</id>
            <goals>
                <goal>check</goal>
            </goals>
            <configuration>
                <rules>
                    <rule>
                        <element>BUNDLE</element>
                        <limits>
                            <limit>
                                <counter>LINE</counter>
                                <value>COVEREDRATIO</value>
                                <minimum>0.80</minimum>
                            </limit>
                            <limit>
                                <counter>BRANCH</counter>
                                <value>COVEREDRATIO</value>
                                <minimum>0.80</minimum>
                            </limit>
                        </limits>
                    </rule>
                </rules>
            </configuration>
        </execution>
    </executions>
</plugin>
```

---

## 4. A Armadilha da Vaidade: Por que 100% de Cobertura Não Garante Zero Bugs?

> **Frase clássica da engenharia de software:**  
> *"Cobertura de código é uma excelente ferramenta para encontrar **o que NÃO foi testado**, mas é uma péssima ferramenta para provar que **o que foi executado está bem testado**."*

### O Perigo do "Teste Sem Assert" (*Assertion-Free Test*)

Observe o teste abaixo:

```java
@Test
void testeMentirosoSoParaBaterMetaDoJacoco() {
    // Chama o método passando pelos ifs, mas NÃO FAZ NENHUM ASSERT!
    service.classificarRisco(500.0, false, false, 0);
    service.classificarRisco(15000.0, true, true, 3);
}
```

- **O que o JaCoCo mostra?** Linhas **100% Verdes**! Porque a CPU passou por aquelas linhas.
- **O que o teste valida?** **Absolutamente nada!** Se o método retornar `null` ou o valor errado, o teste continuará passando.

### Boas Práticas no Uso de Métricas de Cobertura

1. **Use o relatório do JaCoCo como um mapa de calor (radar):** Abra o HTML após implementar uma feature ou sessão de TDD para procurar **linhas vermelhas** e **losangos amarelos** que representam regras de negócio esquecidas.
2. **Priorize *Branch Coverage* nas classes de domínio e serviço (`Service`):** É onde moram as decisões críticas (`if/else`, cálculos, validações).
3. **Não escreva testes inúteis apenas para inflar número:** Testar getters/setters triviais ou o método `SpringApplication.run(Main.class)` não agrega proteção contra regressão.
4. **Combine Cobertura com Qualidade de Asserções:** Cada ramo coberto no JaCoCo deve corresponder a uma asserção clara (`assertEquals`, `assertThrows`, `assertTrue`) validando o contrato de saída.

---

## 5. Pesquisa Individual Guiada (Parte 2 da Aula)

Durante o bloco de pesquisa individual, investigue e anote com suas palavras as respostas para as 4 questões abaixo para o nosso debate:

1. **Line Coverage vs. Branch Coverage:** Como é possível que um método tenha **100% de Cobertura de Linhas (*Line Coverage*)**, mas apenas **50% de Cobertura de Ramificações (*Branch Coverage*)**? Dê um exemplo curto de código com `if`.
2. **Complexidade Ciclomática (*Cyclomatic Complexity*):** O que significa a coluna `Cxty` no relatório do JaCoCo e qual é a relação dela com a quantidade de testes unitários que precisamos escrever para um método?
3. **Limitações da Cobertura e Teste de Mutação (*Mutation Testing / PITest*):** Por que 100% de cobertura no JaCoCo não impede que um teste sem `assertEquals` passe? Como ferramentas de **Teste de Mutação** (como o **PIT / PITest** em Java) descobrem se os nossos testes realmente detectam bugs?
4. **Quality Gates no CI/CD (`jacoco:check` e SonarQube):** Para que serve o goal `jacoco:check` em uma esteira de Integração Contínua (GitHub Actions / GitLab CI) e quais tipos de classes costumam ser excluídas (`<excludes>`) da cobrança de cobertura em projetos Spring Boot reais?

---

## 6. Exercícios Práticos de Fixação (Parte 3 da Aula)

### Contexto: Caça aos Losangos Amarelos e Linhas Vermelhas em `PoliticaDevolucaoService`

No pacote `com.ada.demo.aula08`, temos a classe `PoliticaDevolucaoService`, responsável por aprovar ou negar solicitações de devolução e reembolso do nosso E-Commerce:

- **Validação de entrada:** `valorPago <= 0` ou `diasDesdeEntrega < 0` lançam `IllegalArgumentException`;
- **Produto com defeito de fábrica (`produtoComDefeito == true`):**
  - Até **30 dias** da entrega → Aprovada com **reembolso integral (100%)** e taxa `0.0`;
  - Acima de **30 dias** → Negada (`aprovada = false`, reembolso `0.0`);
- **Devolução por arrependimento (`produtoComDefeito == false`):**
  - Acima de **7 dias** da entrega → Negada (`aprovada = false`, reembolso `0.0`);
  - Até **7 dias**, com **lacre rompido (`lacreRompido == true`)** e **cliente comum (`clienteVip == false`)** → Aprovada com retenção de **15% de taxa de reposição**;
  - Até **7 dias**, com **lacre intacto** OU **cliente VIP (`clienteVip == true`)** → Aprovada com **reembolso integral (100%)** e isenção de taxa.

### Passo a Passo da Atividade

1. **Rode os testes e abra o relatório HTML do JaCoCo:**
   ```bash
   mvn test
   ```
   Abra o arquivo gerado em:
   `target/site/jacoco/index.html` → clique no pacote `com.ada.demo.aula08` → clique em `PoliticaDevolucaoService`.
2. **Simule uma cobertura incompleta:**
   - Na classe `PoliticaDevolucaoServiceTest`, comente temporariamente os 6 testes da seção `"TESTES COMPLEMENTARES DO EXERCÍCIO"`, deixando apenas os 2 primeiros testes iniciais ativos.
   - Rode `mvn test -Dtest=PoliticaDevolucaoServiceTest` e atualize a página `target/site/jacoco/com.ada.demo.aula08/PoliticaDevolucaoService.html` no navegador.
   - Observe quais linhas ficaram **vermelhas** e quais `if`s ficaram com **losango amarelo**!
3. **Construa (ou descomente e estude) os 6 cenários complementares** até atingir **100% de Line Coverage e 100% de Branch Coverage** na classe `PoliticaDevolucaoService`:
   - Produto com defeito solicitado após 30 dias (`31` dias) → Devolução negada;
   - Arrependimento solicitado após 7 dias (`8` dias) → Devolução negada;
   - Arrependimento dentro de 7 dias com lacre rompido e cliente NÃO VIP → Reembolso de `85%` e taxa de `15%`;
   - Arrependimento dentro de 7 dias com lacre rompido, mas cliente VIP → Reembolso de `100%` (elimina o losango amarelo do `if (lacreRompido && !clienteVip)`);
   - Exceção para `valorPago <= 0`;
   - Exceção para `diasDesdeEntrega < 0`.
4. **Valide o Quality Gate completo do projeto:**
   ```bash
   mvn test jacoco:check
   ```
