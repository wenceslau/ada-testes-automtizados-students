package com.ada.aulas.aula04;

import com.ada.aulas.aula02.RecursoNaoEncontradoException;
import com.ada.aulas.aula02.RegraNegocioException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

/**
 * Serviço construído via TDD (Test Driven Development) durante o Live Coding da Aula 04.
 *
 * <p>Card de Requisitos de Negócio especificados pelo Product Owner:
 * <ol>
 *   <li><b>RN01 - Validação básica:</b> O código do cupom é obrigatório e o valor da compra deve ser maior que zero ({@link IllegalArgumentException}).</li>
 *   <li><b>RN02 - Existência do cupom:</b> O código deve ser normalizado (sem espaços nas pontas e em maiúsculas). Caso não exista no banco, lançar {@link RecursoNaoEncontradoException}.</li>
 *   <li><b>RN03 - Cupom ativo e dentro da validade:</b> Cupons inativos ou com data de validade anterior a hoje ({@code LocalDate.now()}) devem ser recusados com {@link RegraNegocioException}.</li>
 *   <li><b>RN04 - Valor mínimo da compra:</b> Se o valor da compra for menor que o {@code valorMinimoCompra} exigido pelo cupom, lançar {@link RegraNegocioException}.</li>
 *   <li><b>RN05 - Cálculo com teto máximo (Cap):</b> Aplicar o percentual de desconto sobre o valor da compra. Se o desconto calculado ultrapassar {@code descontoMaximo} (quando maior que zero), limitar o desconto a {@code descontoMaximo}.</li>
 * </ol>
 */
@Service
public class CupomDescontoService {

    private final CupomRepository cupomRepository;

    public CupomDescontoService(CupomRepository cupomRepository) {
        this.cupomRepository = cupomRepository;
    }

    public double aplicarCupom(String codigoCupom, double valorCompra) {
        if (codigoCupom == null || codigoCupom.isBlank()) {
            throw new IllegalArgumentException("O código do cupom é obrigatório.");
        }
        if (valorCompra <= 0) {
            throw new IllegalArgumentException("O valor da compra deve ser maior que zero.");
        }

        String codigoNormalizado = codigoCupom.trim().toUpperCase();

        Cupom cupom = cupomRepository.findByCodigo(codigoNormalizado)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cupom não encontrado: " + codigoNormalizado));

        if (!cupom.isAtivo()) {
            throw new RegraNegocioException("Este cupom está inativo.");
        }

        if (cupom.getDataValidade().isBefore(LocalDate.now())) {
            throw new RegraNegocioException("Este cupom está expirado.");
        }

        if (valorCompra < cupom.getValorMinimoCompra()) {
            throw new RegraNegocioException(
                    "O valor da compra não atingiu o mínimo exigido pelo cupom: R$ " + cupom.getValorMinimoCompra()
            );
        }

        double valorDesconto = valorCompra * (cupom.getPercentualDesconto() / 100.0);

        if (cupom.getDescontoMaximo() > 0 && valorDesconto > cupom.getDescontoMaximo()) {
            valorDesconto = cupom.getDescontoMaximo();
        }

        return valorCompra - valorDesconto;
    }
}
