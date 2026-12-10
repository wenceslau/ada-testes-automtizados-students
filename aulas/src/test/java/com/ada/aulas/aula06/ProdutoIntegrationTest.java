package com.ada.aulas.aula06;

import com.ada.aulas.aula02.PedidoRepository;
import com.ada.aulas.aula02.Produto;
import com.ada.aulas.aula02.ProdutoRepository;
import com.ada.aulas.aula03.BaixaEstoqueRequest;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Suíte de Testes de Integração para o fluxo completo de Produto (Live Coding da Aula 06).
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
    private ObjectMapper objectMapper;

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private PedidoRepository pedidoRepository;

    @BeforeEach
    void limparBancoDeDados() {
        // Garante isolamento total entre os testes limpando as tabelas antes de cada @Test
        pedidoRepository.deleteAll();
        produtoRepository.deleteAll();
    }

    @Test
    @DisplayName("Deve cadastrar produto via POST /produtos e persistir o registro de verdade no banco H2")
    void deveCadastrarProdutoEPersistirNoBancoH2() throws Exception {
        // 1. Arrange
        Produto novoProduto = new Produto(null, "Monitor Ultrawide", "MON-UW-34", 2800.0, 15, true);

        // 2. Act (Dispara o POST real passando por todas as camadas)
        mockMvc.perform(post("/produtos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(novoProduto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.sku").value("MON-UW-34"));

        // 3. Assert no Banco de Dados (Prova que o registro realmente foi gravado no H2!)
        Optional<Produto> salvoNoBanco = produtoRepository.findBySku("MON-UW-34");
        assertTrue(salvoNoBanco.isPresent());
        assertEquals("Monitor Ultrawide", salvoNoBanco.get().getNome());
        assertEquals(15, salvoNoBanco.get().getQuantidadeEstoque());
    }

    @Test
    @DisplayName("Deve impedir o cadastro de dois produtos com o mesmo SKU no banco H2 (retornando 422)")
    void deveImpedirCadastroDeSkuDuplicadoNoBancoReal() throws Exception {
        // 1. Arrange: Salva o primeiro produto diretamente no banco H2
        produtoRepository.save(new Produto(null, "Teclado Mecânico", "TEC-MEC-01", 350.0, 20, true));

        Produto tentativaDuplicada = new Produto(null, "Outro Teclado", "TEC-MEC-01", 400.0, 5, true);

        // 2. Act & 3. Assert
        mockMvc.perform(post("/produtos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(tentativaDuplicada)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.erro").value("Já existe um produto cadastrado com o SKU: TEC-MEC-01"));

        // Continua existindo apenas 1 produto na tabela!
        assertEquals(1, produtoRepository.count());
    }

    @Test
    @DisplayName("Deve buscar um produto previamente salvo no H2 via GET /produtos/{id}")
    void deveBuscarProdutoSalvoNoBancoViaGet() throws Exception {
        // Arrange
        Produto salvo = produtoRepository.save(new Produto(null, "Mouse Gamer", "MOU-07", 220.0, 12, true));

        // Act & Assert
        mockMvc.perform(get("/produtos/{id}", salvo.getId())
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(salvo.getId()))
                .andExpect(jsonPath("$.nome").value("Mouse Gamer"))
                .andExpect(jsonPath("$.sku").value("MOU-07"));
    }

    @Test
    @DisplayName("Deve atualizar o saldo de estoque no banco H2 ao chamar PATCH /produtos/{id}/estoque")
    void deveBaixarEstoqueNoBancoH2ViaPatch() throws Exception {
        // Arrange
        Produto salvo = produtoRepository.save(new Produto(null, "SSD NVMe 1TB", "SSD-1TB", 550.0, 10, true));
        BaixaEstoqueRequest request = new BaixaEstoqueRequest(4);

        // Act
        mockMvc.perform(patch("/produtos/{id}/estoque", salvo.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantidadeEstoque").value(6));

        // Assert diretamente no banco H2
        Produto atualizadoNoBanco = produtoRepository.findById(salvo.getId()).orElseThrow();
        assertEquals(6, atualizadoNoBanco.getQuantidadeEstoque());
    }
}
