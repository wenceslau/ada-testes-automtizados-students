package com.ada.aulas.aula06;

import com.ada.aulas.aula02.PedidoRepository;
import com.ada.aulas.aula02.Produto;
import com.ada.aulas.aula02.ProdutoRepository;
import com.ada.aulas.aula03.BaixaEstoqueRequest;
import com.ada.aulas.aula03.ProdutoRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Suíte de Testes de Integração para o fluxo completo de Produto
 *
 * <p>Diferente das Aulas 02 e 03, aqui NÃO usamos Mocks para o Service ou Repository:
 * a requisição HTTP passa pelo {@code ProdutoController -> ProdutoService -> ProdutoRepository -> Banco H2} reais!
 */
@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Aula 06 - Testes de Integração de Produto (Controller + Service + JPA + H2)")
class ProdutoIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void limparBancoDeDados() {
        // Garante isolamento total entre os testes limpando as tabelas antes de cada @Test
        produtoRepository.deleteAll();
    }

    @Test
    @DisplayName("Deve cadastrar produto via POST /produtos e persistir o registro de verdade no banco H2")
    void deveCadastrarProdutoEPersistirNoBancoH2() throws Exception {
        // 1. Arrange
        ProdutoRequest produto = new ProdutoRequest( "Monitor 24 polegadas", "MONITOR-24", 1200.00, 10, true);

        // 2. Act (Dispara o POST real passando por todas as camadas)
        mockMvc.perform(post("/produtos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(produto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nome").value("Monitor 24 polegadas"));

        // 3. Assert no Banco de Dados (Prova que o registro realmente foi gravado no H2!)
        Optional<Produto> produtoSalvo = produtoRepository.findBySku("MONITOR-24");
        assertTrue(produtoSalvo.isPresent());
        assertEquals("Monitor 24 polegadas", produtoSalvo.get().getNome());
        assertEquals(10, produtoSalvo.get().getQuantidadeEstoque());
    }

    @Test
    @DisplayName("Deve impedir o cadastro de dois produtos com o mesmo SKU no banco H2 (retornando 422)")
    void deveImpedirCadastroDeSkuDuplicadoNoBancoReal() throws Exception {

        // 1. Arrange: Salva o primeiro produto diretamente no banco H2
        ProdutoRequest produtoRequest = new ProdutoRequest("Teclado Mecânico", "TECLADO-MEC", 350.00, 20, true);
        produtoRepository.save(produtoRequest.toEntity());

        ProdutoRequest produtoDuplicado = new ProdutoRequest("Outro Mecânico", "TECLADO-MEC", 350.00, 20, true);

        // 2. Act & 3. Assert
        mockMvc.perform(post("/produtos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(produtoDuplicado)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.erro").value("Já existe um produto cadastrado com o SKU: TECLADO-MEC"));

        // Assert no Banco de Dados, Continua a existir apenas 1 produto na tabela!
        assertEquals(1, produtoRepository.count());
    }

    @Test
    @DisplayName("Deve buscar um produto previamente salvo no H2 via GET /produtos/{id}")
    void deveBuscarProdutoSalvoNoBancoViaGet() throws Exception {
        // Arrange
        ProdutoRequest produtoRequest = new ProdutoRequest("Mouse Gamer", "MOUSE-GAMER", 150.00, 30, true);
        Produto produtoSalvo = produtoRepository.save(produtoRequest.toEntity());

        // Act & Assert
        mockMvc.perform(get("/produtos/{id}", produtoSalvo.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(produtoSalvo.getId()))
                .andExpect(jsonPath("$.nome").value("Mouse Gamer"))
                .andExpect(jsonPath("$.sku").value("MOUSE-GAMER"));
    }

    @Test
    @DisplayName("Deve atualizar o saldo de estoque no banco H2 ao chamar PATCH /produtos/{id}/estoque")
    void deveBaixarEstoqueNoBancoH2ViaPatch() throws Exception {
        // Arrange
        ProdutoRequest produtoRequest = new ProdutoRequest("Headset Gamer", "HEADSET-GAMER", 200.00, 50, true);
        Produto produtoSalvo = produtoRepository.save(produtoRequest.toEntity());
        BaixaEstoqueRequest baixaEstoqueRequest = new BaixaEstoqueRequest(5);

        // Act
        mockMvc.perform(patch("/produtos/{id}/estoque", produtoSalvo.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(baixaEstoqueRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantidadeEstoque").value(45));

        // Assert diretamente no banco H2
        Optional<Produto> produtoAtualizado = produtoRepository.findById(produtoSalvo.getId());
        assertTrue(produtoAtualizado.isPresent());
        assertEquals(45, produtoAtualizado.get().getQuantidadeEstoque());
    }
}
