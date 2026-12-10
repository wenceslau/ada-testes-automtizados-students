package com.ada.aulas.aula08;

import org.springframework.stereotype.Service;

/**
 * Serviço de análise de risco antifraude de pedidos do E-Commerce (Live Coding do Professor - Aula 08).
 *
 * <p>Projetado especificamente para demonstrar no relatório visual do <b>JaCoCo</b>:
 * <ul>
 *     <li><b>Line Coverage (Cobertura de Linhas):</b> Linhas verdes vs. linhas vermelhas;</li>
 *     <li><b>Branch Coverage (Cobertura de Ramificações):</b> Losangos amarelos (condições compostas {@code &&} e {@code ||}
 *         parcialmente testadas) vs. losangos verdes (100% das decisões testadas);</li>
 *     <li><b>Complexidade Ciclomática:</b> Quantidade de caminhos linearmente independentes pelo método.</li>
 * </ul>
 */
@Service
public class AnalisadorRiscoPedidoService {

    /**
     * Classifica o nível de risco de um pedido com base no valor, perfil do cliente,
     * origem da transação e histórico de contestações (chargebacks).
     *
     * @param valorPedido          valor total do pedido em reais (deve ser maior que zero)
     * @param clienteNovo          {@code true} se for a primeira compra do cliente na plataforma
     * @param compraInternacional  {@code true} se o cartão ou endereço de entrega for do exterior
     * @param historicoChargebacks quantidade de chargebacks anteriores registrados para o cliente (não pode ser negativo)
     * @return o {@link NivelRiscoPedido} calculado
     */
    public NivelRiscoPedido classificarRisco(
            double valorPedido,
            boolean clienteNovo,
            boolean compraInternacional,
            int historicoChargebacks
    ) {
        if (valorPedido <= 0) {
            throw new IllegalArgumentException("O valor do pedido deve ser maior que zero.");
        }
        if (historicoChargebacks < 0) {
            throw new IllegalArgumentException("O histórico de chargebacks não pode ser negativo.");
        }

        // Regra 1: Bloqueio imediato (2 ou mais chargebacks OU compra internacional acima de R$ 10.000)
        // Dica JaCoCo: São 3 combinações lógicas possíveis para testar todos os ramos (branches) deste 'if'!
        if (historicoChargebacks >= 2 || (compraInternacional && valorPedido > 10000.0)) {
            return NivelRiscoPedido.BLOQUEADO;
        }

        // Regra 2: Risco Alto (Cliente novo fazendo pedido a partir de R$ 3.000 OU cliente com 1 chargeback prévio)
        if ((clienteNovo && valorPedido >= 3000.0) || historicoChargebacks == 1) {
            return NivelRiscoPedido.ALTO;
        }

        // Regra 3: Risco Moderado (Compra internacional de valor normal OU pedido nacional a partir de R$ 1.500)
        if (compraInternacional || valorPedido >= 1500.0) {
            return NivelRiscoPedido.MODERADO;
        }

        // Regra 4: Caso padrão — Risco Baixo
        return NivelRiscoPedido.BAIXO;
    }

    /**
     * Indica se o pedido precisa passar por fila de revisão manual da equipe de prevenção a fraudes.
     */
    public boolean exigeRevisaoHumana(NivelRiscoPedido nivel) {
        if (nivel == null) {
            throw new IllegalArgumentException("O nível de risco não pode ser nulo.");
        }
        return nivel == NivelRiscoPedido.ALTO || nivel == NivelRiscoPedido.BLOQUEADO;
    }
}
