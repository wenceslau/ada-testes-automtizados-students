# Aula 08 — Abrangência e Cobertura de Testes com JaCoCo

**Prof. Wenceslau Neto · Ada Tech · Testes Automatizados (BE-JV-011)**

---

## Slide 1 — 1. O Problema: "87 Testes Passando... Mas o Que Ficou Sem Teste?"

> 🎬 **Imagine o cenário:** O time do E-Commerce comemora porque o comando `mvn test` mostra **87 testes passando (`BUILD SUCCESS`)**. Na sexta-feira à noite, uma compra internacional fraudulenta de **R$ 15.000,00** passa direto sem bloqueio!

### O que aconteceu no código (`AnalisadorRiscoPedidoService.java`)?

```java
// Regra 1: Bloqueio imediato (2+ chargebacks OU compra internacional > R$ 10.000)
if (historicoChargebacks >= 2 || (compraInternacional && valorPedido > 10000.0)) {
    return NivelRiscoPedido.BLOQUEADO;
}
```

- **Por que ninguém percebeu antes?**
  - Havia um teste para `historicoChargebacks = 2`.
  - Logo, **a linha do `if` e a linha do `return` foram executadas**!
  - Mas **nenhum teste** exercitou a segunda condição (`compraInternacional && valorPedido > 10000.0`).
- 🎯 **A Pergunta da Aula 08:** Como enxergar, de forma radiográfica e automatizada, **quais linhas e quais ramificações lógicas (`if`, `else`, `&&`, `||`) nunca foram testadas**?

---

## Slide 2 — 1. O que é o JaCoCo e Como Ele Funciona nos Bastidores?

O **JaCoCo (*Java Code Coverage*)** é a ferramenta padrão do ecossistema Java para medir cobertura de testes.

```mermaid
flowchart LR
    M["1. mvn test"] --> A["2. jacoco:prepare-agent<br/>Anexa Java Agent (-javaagent)<br/>na JVM do Surefire"]
    A --> B["3. Instrumentação em Memória<br/>Insere sondas (probes) no Bytecode<br/>(.class) sem tocar no .java"]
    B --> C["4. Execução JUnit 5<br/>Registra linhas e desvios<br/>em target/jacoco.exec"]
    C --> D["5. jacoco:report<br/>Gera painel HTML visual em<br/>target/site/jacoco/index.html"]
    D --> E["6. jacoco:check<br/>Quality Gate no CI/CD<br/>(Ex.: mínimo 80%)"]
```

### Por que a Instrumentação *On-the-Fly* é tão rápida?
- O JaCoCo **não modifica seus arquivos `.java`** e não precisa recompilar o projeto duas vezes.
- O agente intercepta o `ClassLoader` da JVM no momento em que o teste carrega a classe e marca cada bloco de bytecode e salto condicional (*jump instruction*) com um booleano ultra-leve!

---

## Slide 3 — 2. As 5 Métricas do Painel HTML do JaCoCo (`index.html`)

Ao abrir `target/site/jacoco/index.html`, o JaCoCo apresenta 5 indicadores complementares:

| Coluna no JaCoCo | O que mede na prática? | Nível de Confiabilidade |
| :--- | :--- | :--- |
| **1. Instructions (`Cov.`)** | Instruções de bytecode da JVM executadas | Médio (independe de formatação/quebra de linha) |
| **2. Branches (`Cov.`)** | **Desvios lógicos (`if`, `else`, `switch`, `&&`, `\|\|`, `?:`) testados tanto para `true` quanto para `false`** | ⭐ **Altíssimo (Métrica-Chave!)** |
| **3. Cxty (*Complexidade Ciclomática*)** | Quantidade de caminhos linearmente independentes (`1 + decisões`) | Indica o **mínimo de testes** necessários para cobrir todos os caminhos |
| **4. Lines** | Linhas do arquivo `.java` pelas quais a execução passou | Bom para leitura visual rápida |
| **5. Methods / Classes** | Métodos e classes que tiveram ao menos 1 instrução executada | Identifica métodos inteiros esquecidos |

---

## Slide 4 — 2. Line Coverage vs. Branch Coverage (O Mistério do Losango Amarelo!)

> ⚠️ **A Confusão Mais Comum:** *"Minha linha está verde, então meu `if` está 100% testado!"* — **ERRADO!**

### Veja a diferença com um único teste:

```java
// Código de Produção:
if (clienteNovo && valorPedido >= 3000.0) {   // <-- Linha com 2 decisões (4 ramos possíveis no bytecode)
    return NivelRiscoPedido.ALTO;
}
```

| Quantos Testes Rodaram? | Cenário Testado | Line Coverage | Branch Coverage no Losango | O que o JaCoCo diz ao passar o mouse? |
| :--- | :--- | :--- | :--- | :--- |
| **Apenas 1 teste** | `clienteNovo = true, valor = 3500` | **100% (Linha Verde)** | 🟡 **25% a 50% (Losango Amarelo!)** | *"3 of 4 branches missed"* — nunca testou quando `clienteNovo` é `false` nem quando `clienteNovo` é `true` com valor `< 3000`! |
| **3 testes cobrindo os desvios** | `(true, 3500)`, `(false, 3500)`, `(true, 400)` | **100% (Linha Verde)** | 🟢 **100% (Losango Verde!)** | *"All 4 branches covered"* — todas as decisões testadas para `true` e `false`! |

### Guia Rápido das Cores no Relatório do Código-Fonte

- 🟢 **Linha Verde / Losango Verde:** Todas as instruções e todos os ramos (`true` e `false`) daquela linha foram exercitados.
- 🟡 **Linha Amarela / Losango Amarelo:** Execução **parcial** — a CPU passou pela linha, mas um ou mais desvios condicionais (`if`, `&&`, `||`, `?:`) nunca foram testados.
- 🔴 **Linha Vermelha / Losango Vermelho:** Código morto para a suíte de testes — **nenhum teste** chegou até ali.

---

## Slide 5 — 2. Anatomia Completa dos Branches em `AnalisadorRiscoPedidoService`

No nosso projeto (`com.ada.demo.aula08`), o método `classificarRisco(...)` tem condições compostas que exigem atenção cirúrgica:

```text
Regra 1: if (historicoChargebacks >= 2 || (compraInternacional && valorPedido > 10000.0))
         ├── Ramo A: historicoChargebacks >= 2 é TRUE  -> Curto-circuito! Entra direto no BLOQUEADO
         ├── Ramo B: chargebacks < 2 (FALSE), compraInternacional é TRUE e valorPedido > 10000 é TRUE -> BLOQUEADO
         ├── Ramo C: chargebacks < 2 (FALSE), compraInternacional é FALSE -> Segue para a Regra 2
         └── Ramo D: chargebacks < 2 (FALSE), compraInternacional é TRUE, mas valorPedido <= 10000 (FALSE) -> Segue para a Regra 2
```

> 💡 **Por que o Curto-Circuito (`Short-Circuit`) do Java importa nos testes?**
>
> No Java, em `A || B`, quando `A` é `true`, o Java **nem avalia `B`**! Em `X && Y`, quando `X` é `false`, o Java **nem avalia `Y`**!
> Por isso, para o losango do JaCoCo ficar **100% verde (🟢)**, precisamos de casos de teste que forcem a avaliação do segundo operando!

---

## Slide 6 — 3. Configurando o `jacoco-maven-plugin` no `pom.xml`

```xml
<plugin>
    <groupId>org.jacoco</groupId>
    <artifactId>jacoco-maven-plugin</artifactId>
    <version>0.8.12</version>
    <configuration>
        <excludes>
            <!-- Exclui a classe de bootstrap que só chama SpringApplication.run() -->
            <exclude>com/ada/demo/Main.class</exclude>
        </excludes>
    </configuration>
    <executions>
        <!-- 1. Instrumenta o bytecode em memória antes dos testes -->
        <execution>
            <id>prepare-agent</id>
            <goals><goal>prepare-agent</goal></goals>
        </execution>
        <!-- 2. Gera target/site/jacoco/index.html ao final do 'mvn test' -->
        <execution>
            <id>report</id>
            <phase>test</phase>
            <goals><goal>report</goal></goals>
        </execution>
        <!-- 3. Quality Gate: falha o build se LINE ou BRANCH ficar abaixo de 80% -->
        <execution>
            <id>check</id>
            <goals><goal>check</goal></goals>
            <!-- Regras de limite mínimo (0.80 = 80%) -->
        </execution>
    </executions>
</plugin>
```

---

## Slide 7 — 3. A Armadilha da Vaidade: "100% de Cobertura = Zero Bugs?"

> 🚨 **Cuidado com a Métrica de Vaidade (*Goodhart's Law*):**
> *"Quando uma medida se torna uma meta cega, ela deixa de ser uma boa medida."*

### O "Teste Sem Assert" que Engana o JaCoCo (Mas Não Engana a Produção!)

```java
@Test
void testeSemAssertQuePintaTudoDeVerde() {
    // Passa por todas as linhas do método, mas NÃO VERIFICA NADA!
    service.classificarRisco(500.0, false, false, 0);
    service.classificarRisco(12000.0, false, true, 0);
    service.classificarRisco(3500.0, true, false, 0);
}
```

| O que o JaCoCo informa nesse teste? | O que acontece se alguém trocar `return BLOQUEADO` por `return BAIXO`? |
| :--- | :--- |
| 🟢 **100% de Linhas Cobertas!** | 😱 **O teste continua passando (`GREEN`) e a fraude vai para produção!** |

### Como a indústria protege contra "Testes Sem Assert"?
1. **Code Review focado nas Asserções (Aba `Assert` do padrão AAA):** Todo teste deve validar explicitamente o retorno, a mudança de estado ou a exceção lançada.
2. **Teste de Mutação (*Mutation Testing* com PITest):** Uma ferramenta que introduz pequenos bugs artificiais (*mutantes*, como trocar `>` por `<` ou `true` por `false`) no bytecode e verifica se algum teste falha (*mata o mutante*). Se o código mudar e nenhum teste falhar, o mutante sobreviveu!

---

## Slide 8 — 4. Quality Gates no Mundo Real: O que Cobrar e O que Excluir?

Em pipelines corporativos (**GitHub Actions / GitLab CI + SonarQube + `mvn jacoco:check`**), qual é a meta saudável de cobertura?

| Camada / Tipo de Classe | Meta Recomendada de Cobertura | Justificativa Arquitetural |
| :--- | :--- | :--- |
| **Domínio & Services (`Service`, Regras de Negócio, Cálculos)** | **90% a 100% (Linha e Branch)** | É o coração da aplicação onde um `if` errado gera prejuízo financeiro ou bug crítico |
| **Controllers & Exception Handlers (`Controller`)** | **80% a 90%** | Garante contratos HTTP, validações de entrada e códigos de status (`200`, `201`, `400`, `404`, `422`) |
| **Classes de Configuração / Bootstrap (`Main.java`, `*Config`)** | **Excluídas do cálculo unitário (`<excludes>`)** | Já são validadas pela subida do contexto nos Testes de Integração (`@SpringBootTest`) |
| **DTOs / Records Puros sem regra de negócio** | **Opcional / Cobertos indiretamente** | Não faz sentido escrever `getter/setter test`; eles são cobertos naturalmente pelos testes de Service e Controller |

---

## Slide 9 — 5. Dinâmica da Aula: Pesquisa Guiada + Desafio `PoliticaDevolucaoService`

### 🔎 Parte 2 — Pesquisa Individual Guiada (4 Questões)
1. **Line Coverage vs. Branch Coverage:** Como ter 100% de linha e apenas 50% de branch?
2. **Complexidade Ciclomática (`Cxty`):** Como calcular o número mínimo de testes de um método?
3. **Teste sem Assert & Teste de Mutação (PITest):** Como detectar testes que executam código mas não validam nada?
4. **Quality Gate (`jacoco:check`) e `<excludes>`:** Como bloquear PRs sem cobertura no CI/CD de forma pragmática?

### 🛠️ Parte 3 — Mão na Massa (`PoliticaDevolucaoServiceTest`)
- Inspecionar o relatório `target/site/jacoco/com.ada.demo.aula08/PoliticaDevolucaoService.html`.
- Começar com apenas **2 testes** (vendo as linhas vermelhas e o losango amarelo em `if (lacreRompido && !clienteVip)`).
- Implementar os **6 testes complementares** (prazos de 30 e 7 dias, taxa de reposição de 15%, isenção para Cliente VIP e validações de exceção) até cravar **100% Line Coverage e 100% Branch Coverage (🟢)**!
