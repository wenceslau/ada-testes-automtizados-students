package com.ada.aulas.aula03;

import com.ada.aulas.aula02.Produto;
import com.ada.aulas.aula02.ProdutoService;
import com.ada.aulas.aula02.RecursoNaoEncontradoException;
import com.ada.aulas.aula02.RegraNegocioException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Suíte de testes unitários da camada de controle para {@link ProdutoController} (Live Coding do Professor).
 *
 * <p>Utiliza {@code @WebMvcTest} para subir apenas a fatia Web (Controller, Jackson, ExceptionHandler)
 * e {@code @MockitoBean} para substituir o {@link ProdutoService} por um Mock no contexto de teste.
 */
@WebMvcTest(ProdutoController.class)
@DisplayName("Aula 03 - Testes da Camada de Controle (ProdutoController)")
class ProdutoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ProdutoService produtoService;

    @Test
    @DisplayName("POST /produtos - Deve retornar 201 Created e o JSON do produto cadastrado")
    void deveCadastrarProdutoERetornar201() throws Exception {
        // 1. Arrange
        Produto entrada = new Produto(null, "Notebook Gamer", "NOTE-001", 4500.0, 10, true);
        Produto salvo = new Produto(1L, "Notebook Gamer", "NOTE-001", 4500.0, 10, true);

        when(produtoService.cadastrar(any(Produto.class))).thenReturn(salvo);

        // 2. Act & 3. Assert
        mockMvc.perform(post("/produtos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(entrada)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.nome").value("Notebook Gamer"))
                .andExpect(jsonPath("$.sku").value("NOTE-001"))
                .andExpect(jsonPath("$.preco").value(4500.0));

        verify(produtoService).cadastrar(any(Produto.class));
    }

    @Test
    @DisplayName("POST /produtos - Deve retornar 422 Unprocessable Entity quando o SKU já existir")
    void deveRetornar422QuandoSkuJaExistir() throws Exception {
        // Arrange
        Produto duplicado = new Produto(null, "Mouse", "MOUSE-99", 150.0, 5, true);
        when(produtoService.cadastrar(any(Produto.class)))
                .thenThrow(new RegraNegocioException("Já existe um produto cadastrado com o SKU: MOUSE-99"));

        // Act & Assert
        mockMvc.perform(post("/produtos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicado)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.erro").value("Já existe um produto cadastrado com o SKU: MOUSE-99"));
    }

    @Test
    @DisplayName("POST /produtos - Deve retornar 400 Bad Request quando dados forem inválidos")
    void deveRetornar400QuandoDadosForemInvalidos() throws Exception {
        // Arrange
        Produto invalido = new Produto(null, "Teclado", "TEC-01", -10.0, 5, true);
        when(produtoService.cadastrar(any(Produto.class)))
                .thenThrow(new IllegalArgumentException("O preço do produto deve ser maior que zero."));

        // Act & Assert
        mockMvc.perform(post("/produtos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalido)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.erro").value("O preço do produto deve ser maior que zero."));
    }

    @Test
    @DisplayName("GET /produtos/{id} - Deve retornar 200 OK e os dados do produto quando existir")
    void deveBuscarProdutoPorIdERetornar200() throws Exception {
        // Arrange
        Produto existente = new Produto(10L, "Monitor 27\"", "MON-27", 1200.0, 8, true);
        when(produtoService.buscarPorId(10L)).thenReturn(existente);

        // Act & Assert
        mockMvc.perform(get("/produtos/{id}", 10L)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10L))
                .andExpect(jsonPath("$.nome").value("Monitor 27\""))
                .andExpect(jsonPath("$.quantidadeEstoque").value(8));
    }

    @Test
    @DisplayName("GET /produtos/{id} - Deve retornar 404 Not Found quando o produto não existir")
    void deveRetornar404QuandoProdutoNaoExistir() throws Exception {
        // Arrange
        when(produtoService.buscarPorId(999L))
                .thenThrow(new RecursoNaoEncontradoException("Produto não encontrado com ID: 999"));

        // Act & Assert
        mockMvc.perform(get("/produtos/{id}", 999L)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.erro").value("Produto não encontrado com ID: 999"));
    }

    @Test
    @DisplayName("PATCH /produtos/{id}/estoque - Deve retornar 200 OK com o estoque atualizado")
    void deveBaixarEstoqueERetornar200() throws Exception {
        // Arrange
        BaixaEstoqueRequest request = new BaixaEstoqueRequest(3);
        Produto atualizado = new Produto(5L, "Headset USB", "HEAD-05", 300.0, 7, true);

        when(produtoService.baixarEstoque(eq(5L), eq(3))).thenReturn(atualizado);

        // Act & Assert
        mockMvc.perform(patch("/produtos/{id}/estoque", 5L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5L))
                .andExpect(jsonPath("$.quantidadeEstoque").value(7));

        verify(produtoService).baixarEstoque(5L, 3);
    }
}
