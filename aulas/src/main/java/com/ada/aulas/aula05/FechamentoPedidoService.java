package com.ada.aulas.aula05;

import com.ada.aulas.aula02.RegraNegocioException;
import org.springframework.stereotype.Service;

/**
 * Serviço de fechamento de pedido (Checkout) utilizado no Live Coding da Aula 05
 * para demonstrar o ciclo Red -> Green -> Refactor.
 *
 * <p>Regras de negócio consolidadas:
 * <ul>
 *   <li><b>Validação:</b> Subtotal deve ser maior que zero; peso deve ser maior que zero;
 *       parcelas devem estar entre 1 e 12; pagamentos à vista (PIX, BOLETO, CARTAO_AVISTA) só aceitam 1 parcela.</li>
 *   <li><b>Desconto por forma de pagamento:</b>
 *     <ul>
 *       <li>{@code PIX}: 10% de desconto sobre o subtotal.</li>
 *       <li>{@code BOLETO}: 5% de desconto sobre o subtotal.</li>
 *       <li>{@code CARTAO_AVISTA} ou {@code CARTAO_PARCELADO}: 0% de desconto.</li>
 *     </ul>
 *   </li>
 *   <li><b>Frete:</b>
 *     <ul>
 *       <li>Grátis (`R$ 0,00`) para clientes VIP ou para compras com subtotal a partir de R$ 500,00.</li>
 *       <li>Caso contrário: taxa fixa de R$ 20,00 (até 5 kg) ou R$ 40,00 (acima de 5 kg).</li>
 *     </ul>
 *   </li>
 *   <li><b>Juros de parcelamento:</b>
 *     <ul>
 *       <li>{@code CARTAO_PARCELADO} em até 6x: sem juros.</li>
 *       <li>{@code CARTAO_PARCELADO} de 7x a 12x: acréscimo de 5% sobre o subtotal.</li>
 *     </ul>
 *   </li>
 * </ul>
 */
@Service
public class FechamentoPedidoService {

    private static final double DESCONTO_PIX = 0.10;
    private static final double DESCONTO_BOLETO = 0.05;
    private static final double JUROS_PARCELAMENTO_LONGO = 0.05;
    private static final double LIMITE_FRETE_GRATIS = 500.0;
    private static final double FRETE_ATE_CINCO_QUILOS = 20.0;
    private static final double FRETE_ACIMA_CINCO_QUILOS = 40.0;

    public ResumoCheckout calcularCheckout(
            double subtotal,
            double pesoKg,
            boolean clienteVip,
            FormaPagamento formaPagamento,
            int parcelas
    ) {
        validarParametros(subtotal, pesoKg, formaPagamento, parcelas);

        double valorDesconto = calcularDesconto(subtotal, formaPagamento);
        double valorFrete = calcularFrete(subtotal, pesoKg, clienteVip);
        double valorAcrescimoJuros = calcularJurosParcelamento(subtotal, formaPagamento, parcelas);

        double valorFinal = subtotal - valorDesconto + valorFrete + valorAcrescimoJuros;
        double valorParcela = valorFinal / parcelas;

        return new ResumoCheckout(
                subtotal,
                valorDesconto,
                valorFrete,
                valorAcrescimoJuros,
                valorFinal,
                parcelas,
                valorParcela
        );
    }

    private void validarParametros(
            double subtotal,
            double pesoKg,
            FormaPagamento formaPagamento,
            int parcelas
    ) {
        if (subtotal <= 0) {
            throw new IllegalArgumentException("O subtotal do pedido deve ser maior que zero.");
        }
        if (pesoKg <= 0) {
            throw new IllegalArgumentException("O peso do pedido deve ser maior que zero.");
        }
        if (formaPagamento == null) {
            throw new IllegalArgumentException("A forma de pagamento é obrigatória.");
        }
        if (parcelas < 1 || parcelas > 12) {
            throw new RegraNegocioException("O número de parcelas deve estar entre 1 e 12.");
        }
        if (formaPagamento != FormaPagamento.CARTAO_PARCELADO && parcelas > 1) {
            throw new RegraNegocioException("Pagamentos à vista (PIX, Boleto ou Cartão à vista) só permitem 1 parcela.");
        }
    }

    private double calcularDesconto(double subtotal, FormaPagamento formaPagamento) {
        return switch (formaPagamento) {
            case PIX -> subtotal * DESCONTO_PIX;
            case BOLETO -> subtotal * DESCONTO_BOLETO;
            case CARTAO_AVISTA, CARTAO_PARCELADO -> 0.0;
        };
    }

    private double calcularFrete(double subtotal, double pesoKg, boolean clienteVip) {
        if (clienteVip || subtotal >= LIMITE_FRETE_GRATIS) {
            return 0.0;
        }
        return pesoKg <= 5.0 ? FRETE_ATE_CINCO_QUILOS : FRETE_ACIMA_CINCO_QUILOS;
    }

    private double calcularJurosParcelamento(double subtotal, FormaPagamento formaPagamento, int parcelas) {
        if (formaPagamento == FormaPagamento.CARTAO_PARCELADO && parcelas > 6) {
            return subtotal * JUROS_PARCELAMENTO_LONGO;
        }
        return 0.0;
    }
}
