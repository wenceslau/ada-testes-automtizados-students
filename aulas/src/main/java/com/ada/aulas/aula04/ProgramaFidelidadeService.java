package com.ada.aulas.aula04;

import com.ada.aulas.aula02.RecursoNaoEncontradoException;
import com.ada.aulas.aula02.RegraNegocioException;
import org.springframework.stereotype.Service;

/**
 * Serviço de Programa de Fidelidade e Cashback (Gabarito dos Exercícios de TDD dos alunos na Aula 04).
 *
 * <p>Card de Requisitos para implementação guiada por testes (TDD):
 * <ul>
 *   <li><b>RN01 - Validação e Existência:</b> O valor da compra deve ser maior que zero ({@link IllegalArgumentException}).
 *       Caso o cliente não possua conta de fidelidade cadastrada, lançar {@link RecursoNaoEncontradoException}.</li>
 *   <li><b>RN02 - Conta Bloqueada:</b> Contas bloqueadas ({@code isBloqueada() == true}) não podem acumular nem resgatar pontos
 *       ({@link RegraNegocioException}).</li>
 *   <li><b>RN03 - Acúmulo de Pontos:</b> Compras abaixo de R$ 50,00 não geram novos pontos (retorna o saldo atual sem salvar no banco).
 *       A partir de R$ 50,00, cada R$ 10,00 inteiros valem 1 ponto para clientes comuns e 2 pontos (dobro) para clientes VIP.
 *       O novo saldo deve ser salvo no repositório.</li>
 *   <li><b>RN04 - Resgate Mínimo e Saldo:</b> O resgate de cashback exige no mínimo 100 pontos por operação
 *       e a conta deve possuir saldo suficiente ({@link RegraNegocioException}).</li>
 *   <li><b>RN05 - Conversão de Cashback:</b> Cada ponto resgatado equivale a R$ 0,05 (ou seja, 100 pontos = R$ 5,00).
 *       Os pontos resgatados devem ser descontados do saldo, a conta deve ser salva no repositório e o valor em reais retornado.</li>
 * </ul>
 */
@Service
public class ProgramaFidelidadeService {

    private final ContaFidelidadeRepository contaRepository;

    public ProgramaFidelidadeService(ContaFidelidadeRepository contaRepository) {
        this.contaRepository = contaRepository;
    }

    public int acumularPontos(String emailCliente, double valorCompra) {
        if (valorCompra <= 0) {
            throw new IllegalArgumentException("O valor da compra deve ser maior que zero.");
        }

        ContaFidelidade conta = buscarContaValida(emailCliente);

        if (valorCompra < 50.0) {
            return conta.getSaldoPontos();
        }

        int blocosDeDezReais = (int) (valorCompra / 10.0);
        int pontosGerados = conta.isClienteVip() ? blocosDeDezReais * 2 : blocosDeDezReais;

        conta.setSaldoPontos(conta.getSaldoPontos() + pontosGerados);
        contaRepository.save(conta);

        return conta.getSaldoPontos();
    }

    public double resgatarCashback(String emailCliente, int pontosParaResgatar) {
        if (pontosParaResgatar <= 0) {
            throw new IllegalArgumentException("A quantidade de pontos para resgate deve ser maior que zero.");
        }

        ContaFidelidade conta = buscarContaValida(emailCliente);

        if (pontosParaResgatar < 100) {
            throw new RegraNegocioException("O resgate mínimo é de 100 pontos.");
        }

        if (conta.getSaldoPontos() < pontosParaResgatar) {
            throw new RegraNegocioException("Saldo de pontos insuficiente para o resgate.");
        }

        conta.setSaldoPontos(conta.getSaldoPontos() - pontosParaResgatar);
        contaRepository.save(conta);

        return pontosParaResgatar * 0.05;
    }

    private ContaFidelidade buscarContaValida(String emailCliente) {
        ContaFidelidade conta = contaRepository.findByEmailCliente(emailCliente)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Conta de fidelidade não encontrada para: " + emailCliente));

        if (conta.isBloqueada()) {
            throw new RegraNegocioException("A conta de fidelidade está bloqueada.");
        }

        return conta;
    }
}
