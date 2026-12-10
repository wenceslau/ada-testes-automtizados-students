package com.ada.aulas.aula08;

/**
 * Resultado da análise de solicitação de devolução e reembolso de um pedido (Aula 08).
 *
 * @param aprovada       {@code true} se a devolução foi aceita
 * @param valorReembolso valor final a ser devolvido ao cliente (já descontada eventual taxa de reposição)
 * @param taxaReposicao  valor retido como taxa logística de reposição de estoque (0.0 quando isento)
 * @param motivo         mensagem explicativa da decisão
 */
public record ResultadoDevolucao(
        boolean aprovada,
        double valorReembolso,
        double taxaReposicao,
        String motivo
) {
}
