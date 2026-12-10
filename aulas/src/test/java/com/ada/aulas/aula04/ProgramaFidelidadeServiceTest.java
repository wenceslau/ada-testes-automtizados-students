package com.ada.aulas.aula04;

import com.ada.aulas.aula02.RecursoNaoEncontradoException;
import com.ada.aulas.aula02.RegraNegocioException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Gabarito completo dos exercícios práticos de TDD da Aula 04 para {@link ProgramaFidelidadeService}.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("Aula 04 - TDD: ProgramaFidelidadeService (Gabarito dos Exercícios)")
class ProgramaFidelidadeServiceTest {

    @Mock
    private ContaFidelidadeRepository contaRepository;

    @InjectMocks
    private ProgramaFidelidadeService fidelidadeService;

    @Test
    @DisplayName("RN01 - Deve lançar RecursoNaoEncontradoException quando o cliente não possuir conta de fidelidade")
    void deveLancarExcecaoQuandoContaNaoExistir() {
        when(contaRepository.findByEmailCliente("inexistente@ada.tech")).thenReturn(Optional.empty());

        assertThrows(
                RecursoNaoEncontradoException.class,
                () -> fidelidadeService.acumularPontos("inexistente@ada.tech", 100.0)
        );
    }

    @Test
    @DisplayName("RN02 - Deve lançar RegraNegocioException ao tentar acumular ou resgatar em conta bloqueada")
    void deveBloquearOperacoesEmContaBloqueada() {
        ContaFidelidade contaBloqueada = new ContaFidelidade(1L, "bloqueado@ada.tech", 200, false, true);
        when(contaRepository.findByEmailCliente("bloqueado@ada.tech")).thenReturn(Optional.of(contaBloqueada));

        assertThrows(
                RegraNegocioException.class,
                () -> fidelidadeService.acumularPontos("bloqueado@ada.tech", 100.0)
        );

        assertThrows(
                RegraNegocioException.class,
                () -> fidelidadeService.resgatarCashback("bloqueado@ada.tech", 100)
        );

        verify(contaRepository, never()).save(any());
    }

    @Test
    @DisplayName("RN03a - Não deve acumular pontos nem salvar no banco para compras abaixo de R$ 50,00")
    void naoDeveAcumularPontosParaCompraAbaixoDeCinquentaReais() {
        ContaFidelidade conta = new ContaFidelidade(1L, "cliente@ada.tech", 30, false, false);
        when(contaRepository.findByEmailCliente("cliente@ada.tech")).thenReturn(Optional.of(conta));

        int saldoFinal = fidelidadeService.acumularPontos("cliente@ada.tech", 49.90);

        assertEquals(30, saldoFinal);
        verify(contaRepository, never()).save(any());
    }

    @Test
    @DisplayName("RN03b - Deve acumular 1 ponto a cada R$ 10 inteiros para cliente comum em compras a partir de R$ 50")
    void deveAcumularPontosParaClienteComum() {
        // Compra de R$ 85,00 -> 8 blocos de R$ 10 -> +8 pontos (saldo vai de 20 para 28)
        ContaFidelidade contaComum = new ContaFidelidade(1L, "comum@ada.tech", 20, false, false);
        when(contaRepository.findByEmailCliente("comum@ada.tech")).thenReturn(Optional.of(contaComum));

        int saldoFinal = fidelidadeService.acumularPontos("comum@ada.tech", 85.0);

        assertEquals(28, saldoFinal);
        verify(contaRepository).save(contaComum);
    }

    @Test
    @DisplayName("RN03c - Deve acumular pontos em dobro (2x) para cliente VIP em compras a partir de R$ 50")
    void deveAcumularPontosEmDobroParaClienteVip() {
        // Compra de R$ 85,00 -> 8 blocos de R$ 10 * 2 (VIP) = +16 pontos (saldo vai de 20 para 36)
        ContaFidelidade contaVip = new ContaFidelidade(2L, "vip@ada.tech", 20, true, false);
        when(contaRepository.findByEmailCliente("vip@ada.tech")).thenReturn(Optional.of(contaVip));

        int saldoFinal = fidelidadeService.acumularPontos("vip@ada.tech", 85.0);

        assertEquals(36, saldoFinal);
        verify(contaRepository).save(contaVip);
    }

    @Test
    @DisplayName("RN04 - Deve lançar RegraNegocioException ao tentar resgatar menos de 100 pontos ou acima do saldo")
    void deveValidarMinimoESaldoNoResgateDeCashback() {
        ContaFidelidade conta = new ContaFidelidade(1L, "cliente@ada.tech", 150, false, false);
        when(contaRepository.findByEmailCliente("cliente@ada.tech")).thenReturn(Optional.of(conta));

        // Menos de 100 pontos
        assertThrows(
                RegraNegocioException.class,
                () -> fidelidadeService.resgatarCashback("cliente@ada.tech", 90)
        );

        // Acima do saldo (tem 150, tentou resgatar 200)
        assertThrows(
                RegraNegocioException.class,
                () -> fidelidadeService.resgatarCashback("cliente@ada.tech", 200)
        );

        verify(contaRepository, never()).save(any());
    }

    @Test
    @DisplayName("RN05 - Deve converter pontos em cashback (R$ 0,05 por ponto), abater do saldo e salvar a conta")
    void deveResgatarCashbackComSucesso() {
        // Saldo inicial: 300 pontos. Resgata 200 pontos -> Cashback de R$ 10,00 e saldo final de 100 pontos.
        ContaFidelidade conta = new ContaFidelidade(1L, "cliente@ada.tech", 300, false, false);
        when(contaRepository.findByEmailCliente("cliente@ada.tech")).thenReturn(Optional.of(conta));

        double valorCashback = fidelidadeService.resgatarCashback("cliente@ada.tech", 200);

        assertEquals(10.0, valorCashback, 0.001);
        assertEquals(100, conta.getSaldoPontos());
        verify(contaRepository).save(conta);
    }
}
