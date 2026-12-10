package com.ada.aulas.aula05;

import org.springframework.stereotype.Service;

/**
 * Serviço de cálculo de comissão mensal
 *
 * <p>Regras de negócio:
 * <ul>
 *   <li><b>Validação:</b> Total vendido não pode ser negativo e devoluções não podem ser negativas ({@link IllegalArgumentException}).</li>
 *   <li><b>Comissão base por nível:</b>
 *     <ul>
 *       <li>{@code JUNIOR}: 3% sobre o total vendido.</li>
 *       <li>{@code PLENO}: 5% sobre o total vendido.</li>
 *       <li>{@code SENIOR}: 7% sobre o total vendido.</li>
 *       <li>{@code ESPECIALISTA}: 10% sobre o total vendido.</li>
 *     </ul>
 *   </li>
 *   <li><b>Bônus de alta performance:</b> Vendas a partir de R$ 50.000,00 recebem +2% adicionais sobre o total vendido.</li>
 *   <li><b>Bônus de meta de equipe:</b> Se {@code bateuMetaEquipe} for {@code true} E o vendedor vendeu pelo menos
 *       R$ 10.000,00 no mês ({@code >= 10000.0}), soma-se um bônus fixo de R$ 500,00.</li>
 *   <li><b>Penalidade por excesso de devoluções:</b> Se o vendedor tiver mais de 5 devoluções no mês ({@code > 5}),
 *       a comissão total calculada sofre um desconto de 10% (multiplica por {@code 0.90}).</li>
 * </ul>
 */
@Service
public class CalculadoraComissaoService {

    private static final double META_ALTA_PERFORMANCE = 50_000.0;
    private static final double PERCENTUAL_ALTA_PERFORMANCE = 0.02;
    private static final double MINIMO_PARA_BONUS_EQUIPE = 10_000.0;
    private static final double VALOR_BONUS_EQUIPE = 500.0;
    private static final int LIMITE_DEVOLUCOES_SEM_PENALIDADE = 5;
    private static final double FATOR_PENALIDADE_DEVOLUCOES = 0.90;

    public double calcularComissao(VendaMensal venda) {
        validarVenda(venda);

        if (venda.totalVendido() == 0.0) {
            return 0.0;
        }

        double comissao = calcularComissaoPercentual(venda.totalVendido(), venda.nivel())
                + calcularBonusMetaEquipe(venda.totalVendido(), venda.bateuMetaEquipe());

        if (venda.devolucoesNoMes() > LIMITE_DEVOLUCOES_SEM_PENALIDADE) {
            comissao *= FATOR_PENALIDADE_DEVOLUCOES;
        }

        return comissao;
    }

    private void validarVenda(VendaMensal venda) {
        if (venda == null) {
            throw new IllegalArgumentException("Os dados da venda mensal são obrigatórios.");
        }
        if (venda.nivel() == null) {
            throw new IllegalArgumentException("O nível do vendedor é obrigatório.");
        }
        if (venda.totalVendido() < 0) {
            throw new IllegalArgumentException("O total vendido não pode ser negativo.");
        }
        if (venda.devolucoesNoMes() < 0) {
            throw new IllegalArgumentException("A quantidade de devoluções não pode ser negativa.");
        }
    }

    private double calcularComissaoPercentual(double totalVendido, NivelVendedor nivel) {
        double percentual = switch (nivel) {
            case JUNIOR -> 0.03;
            case PLENO -> 0.05;
            case SENIOR -> 0.07;
            case ESPECIALISTA -> 0.10;
        };

        if (totalVendido >= META_ALTA_PERFORMANCE) {
            percentual += PERCENTUAL_ALTA_PERFORMANCE;
        }

        return totalVendido * percentual;
    }

    private double calcularBonusMetaEquipe(double totalVendido, boolean bateuMetaEquipe) {
        if (bateuMetaEquipe && totalVendido >= MINIMO_PARA_BONUS_EQUIPE) {
            return VALOR_BONUS_EQUIPE;
        }
        return 0.0;
    }
}
