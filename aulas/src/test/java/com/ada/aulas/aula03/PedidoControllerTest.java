package com.ada.aulas.aula03;

import com.ada.aulas.aula02.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Gabarito completo dos exercícios práticos da Aula 03 para {@link PedidoController}.
 */
@WebMvcTest(PedidoController.class)
@DisplayName("Aula 03 - Testes da Camada de Controle (PedidoController - Gabarito)")
class PedidoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private PedidoService pedidoService;

    @Test
    @DisplayName("POST /pedidos - Deve criar pedido e retornar 201 Created com dados do pedido confirmado")
    void deveCriarPedidoERetornar201() throws Exception {
        // 1. Arrange
        CriarPedidoRequest request = new CriarPedidoRequest("cliente@ada.tech", 1L, 2);
        Produto produto = new Produto(1L, "Cadeira Ergonômica", "CAD-01", 1000.0, 8, true);
        Pedido pedidoCriado = new Pedido(100L, "cliente@ada.tech", produto, 2, 2000.0, StatusPedido.CONFIRMADO);

        when(pedidoService.criarPedido("cliente@ada.tech", 1L, 2)).thenReturn(pedidoCriado);

        // 2. Act & 3. Assert
        mockMvc.perform(post("/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(100L))
                .andExpect(jsonPath("$.emailCliente").value("cliente@ada.tech"))
                .andExpect(jsonPath("$.quantidade").value(2))
                .andExpect(jsonPath("$.valorTotal").value(2000.0))
                .andExpect(jsonPath("$.status").value("CONFIRMADO"));

        verify(pedidoService).criarPedido("cliente@ada.tech", 1L, 2);
    }

    @Test
    @DisplayName("POST /pedidos - Deve retornar 404 Not Found quando o produto do pedido não existir")
    void deveRetornar404QuandoProdutoDoPedidoNaoExistir() throws Exception {
        // Arrange
        CriarPedidoRequest request = new CriarPedidoRequest("cliente@ada.tech", 99L, 1);
        when(pedidoService.criarPedido("cliente@ada.tech", 99L, 1))
                .thenThrow(new RecursoNaoEncontradoException("Produto não encontrado com ID: 99"));

        // Act & Assert
        mockMvc.perform(post("/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.erro").value("Produto não encontrado com ID: 99"));
    }

    @Test
    @DisplayName("POST /pedidos - Deve retornar 422 Unprocessable Entity quando houver falta de estoque")
    void deveRetornar422QuandoEstoqueForInsuficiente() throws Exception {
        // Arrange
        CriarPedidoRequest request = new CriarPedidoRequest("cliente@ada.tech", 3L, 5);
        when(pedidoService.criarPedido("cliente@ada.tech", 3L, 5))
                .thenThrow(new RegraNegocioException("Estoque insuficiente para o produto: Placa de Vídeo"));

        // Act & Assert
        mockMvc.perform(post("/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.erro").value("Estoque insuficiente para o produto: Placa de Vídeo"));
    }

    @Test
    @DisplayName("POST /pedidos - Deve retornar 400 Bad Request quando a quantidade ou e-mail forem inválidos")
    void deveRetornar400QuandoQuantidadeForInvalida() throws Exception {
        // Arrange
        CriarPedidoRequest request = new CriarPedidoRequest("", 1L, 0);
        when(pedidoService.criarPedido("", 1L, 0))
                .thenThrow(new IllegalArgumentException("O e-mail do cliente é obrigatório."));

        // Act & Assert
        mockMvc.perform(post("/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.erro").value("O e-mail do cliente é obrigatório."));
    }

    @Test
    @DisplayName("PATCH /pedidos/{id}/cancelamento - Deve retornar 200 OK e o pedido com status CANCELADO")
    void deveCancelarPedidoERetornar200() throws Exception {
        // Arrange
        Produto produto = new Produto(1L, "Cadeira Ergonômica", "CAD-01", 1000.0, 10, true);
        Pedido pedidoCancelado = new Pedido(50L, "cliente@ada.tech", produto, 2, 2000.0, StatusPedido.CANCELADO);

        when(pedidoService.cancelarPedido(50L)).thenReturn(pedidoCancelado);

        // Act & Assert
        mockMvc.perform(patch("/pedidos/{id}/cancelamento", 50L)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(50L))
                .andExpect(jsonPath("$.status").value("CANCELADO"));

        verify(pedidoService).cancelarPedido(50L);
    }

    @Test
    @DisplayName("PATCH /pedidos/{id}/cancelamento - Deve retornar 422 Unprocessable Entity ao cancelar pedido já enviado")
    void deveRetornar422AoCancelarPedidoJaEnviado() throws Exception {
        // Arrange
        when(pedidoService.cancelarPedido(51L))
                .thenThrow(new RegraNegocioException("Não é possível cancelar um pedido que já foi enviado."));

        // Act & Assert
        mockMvc.perform(patch("/pedidos/{id}/cancelamento", 51L)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.erro").value("Não é possível cancelar um pedido que já foi enviado."));
    }
}
