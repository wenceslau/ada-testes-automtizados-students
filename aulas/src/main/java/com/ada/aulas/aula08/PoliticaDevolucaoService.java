package com.ada.aulas.aula08;

import org.springframework.stereotype.Service;

/**
 * Serviço de avaliação de solicitações de devolução e reembolso do E-Commerce (Exercício Prático - Aula 08).
 *
 * <p>Regras de negócio implementadas:
 * <ol>
 *     <li><b>Validação de entrada:</b> {@code valorPago <= 0} ou {@code diasDesdeEntrega < 0} lançam {@link IllegalArgumentException};</li>
 *     <li><b>Produto com defeito de fábrica:</b> Pode ser devolvido em até <b>30 dias</b> corridos com <b>reembolso integral (100%)</b>,
 *         mesmo que o lacre esteja rompido; após 30 dias, a devolução direta é negada (encaminhar à assistência técnica);</li>
 *     <li><b>Devolução por arrependimento (sem defeito):</b>
 *         <ul>
 *             <li>O prazo legal é de até <b>7 dias</b> corridos após a entrega (acima de 7 dias, a devolução é recusada);</li>
 *             <li>Se o produto estiver com o <b>lacre intacto</b> ({@code lacreRompido == false}), o cliente recebe <b>reembolso integral (100%)</b>;</li>
 *             <li>Se o <b>lacre estiver rompido</b> ({@code lacreRompido == true}), a devolução dentro dos 7 dias é aprovada, mas aplica-se uma
 *                 <b>taxa de reposição de 15%</b> (salvo se o cliente for <b>VIP</b>, que tem isenção da taxa).</li>
 *         </ul>
 *     </li>
 * </ol>
 */
@Service
public class PoliticaDevolucaoService {

    private static final int PRAZO_DEFEITO_DIAS = 30;
    private static final int PRAZO_ARREPENDIMENTO_DIAS = 7;
    private static final double PERCENTUAL_TAXA_REPOSICAO = 0.15;

    public ResultadoDevolucao avaliarDevolucao(
            double valorPago,
            int diasDesdeEntrega,
            boolean produtoComDefeito,
            boolean lacreRompido,
            boolean clienteVip
    ) {
        if (valorPago <= 0) {
            throw new IllegalArgumentException("O valor pago pelo produto deve ser maior que zero.");
        }
        if (diasDesdeEntrega < 0) {
            throw new IllegalArgumentException("A quantidade de dias desde a entrega não pode ser negativa.");
        }

        // Caso 1: Produto com defeito de fábrica (prazo de até 30 dias)
        if (produtoComDefeito) {
            if (diasDesdeEntrega <= PRAZO_DEFEITO_DIAS) {
                return new ResultadoDevolucao(
                        true,
                        valorPago,
                        0.0,
                        "Devolução aprovada integralmente por defeito de fabricação."
                );
            }
            return new ResultadoDevolucao(
                    false,
                    0.0,
                    0.0,
                    "Prazo de 30 dias para troca direta por defeito expirado. Acione a garantia do fabricante."
            );
        }

        // Caso 2: Devolução por arrependimento fora do prazo de 7 dias
        if (diasDesdeEntrega > PRAZO_ARREPENDIMENTO_DIAS) {
            return new ResultadoDevolucao(
                    false,
                    0.0,
                    0.0,
                    "Prazo de 7 dias para devolução por arrependimento expirado."
            );
        }

        // Caso 3: Dentro dos 7 dias, com lacre rompido e cliente NÃO VIP -> cobra taxa de reposição de 15%
        if (lacreRompido && !clienteVip) {
            double taxa = Math.round(valorPago * PERCENTUAL_TAXA_REPOSICAO * 100.0) / 100.0;
            double reembolso = Math.round((valorPago - taxa) * 100.0) / 100.0;
            return new ResultadoDevolucao(
                    true,
                    reembolso,
                    taxa,
                    "Devolução aprovada com retenção de 15% de taxa de reposição por lacre rompido."
            );
        }

        // Caso 4: Dentro dos 7 dias, com lacre intacto OU cliente VIP -> reembolso integral
        return new ResultadoDevolucao(
                true,
                valorPago,
                0.0,
                "Devolução por arrependimento aprovada com reembolso integral."
        );
    }
}
