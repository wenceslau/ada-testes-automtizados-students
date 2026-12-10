package com.ada.aulas.aula04;

import com.ada.aulas.aula02.RecursoNaoEncontradoException;
import com.ada.aulas.aula02.RegraNegocioException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

/**
 * Suíte de testes construída ANTES da implementação durante o Live Coding de Introdução ao TDD (Aula 04).
 *
 * <p>Os testes seguem a ordem exata do Card de Requisitos (RN01 a RN05) para demonstrar como o TDD
 * transforma requisitos de negócio em especificações executáveis.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("Aula 04 - TDD: Especificação Executável do CupomDescontoService")
class CupomDescontoServiceTest {

    @Mock
    private CupomRepository cupomRepository;

    @InjectMocks
    private CupomDescontoService cupomService;

    @Test
    @DisplayName("RN01 - Deve lançar IllegalArgumentException quando código do cupom for vazio ou valor da compra <= 0")
    void deveValidarEntradasObrigatorias() {
        assertThrows(
                IllegalArgumentException.class,
                () -> cupomService.aplicarCupom("   ", 200.0)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> cupomService.aplicarCupom("ADA10", 0.0)
        );

        verifyNoInteractions(cupomRepository);
    }

    @Test
    @DisplayName("RN02 - Deve normalizar o código (trim + uppercase) e lançar RecursoNaoEncontradoException se não existir")
    void deveLancarExcecaoQuandoCupomNaoExistir() {
        // Arrange
        when(cupomRepository.findByCodigo("BLACKFRIDAY")).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(
                RecursoNaoEncontradoException.class,
                () -> cupomService.aplicarCupom("  blackfriday ", 300.0)
        );

        verify(cupomRepository).findByCodigo("BLACKFRIDAY");
    }

    @Test
    @DisplayName("RN03a - Deve lançar RegraNegocioException quando o cupom estiver inativo")
    void deveRecusarCupomInativo() {
        // Arrange
        Cupom cupomInativo = new Cupom(1L, "ADA10", 10.0, 100.0, 50.0, LocalDate.now().plusDays(5), false);
        when(cupomRepository.findByCodigo("ADA10")).thenReturn(Optional.of(cupomInativo));

        // Act & Assert
        RegraNegocioException ex = assertThrows(
                RegraNegocioException.class,
                () -> cupomService.aplicarCupom("ADA10", 200.0)
        );

        assertEquals("Este cupom está inativo.", ex.getMessage());
    }

    @Test
    @DisplayName("RN03b - Deve lançar RegraNegocioException quando o cupom estiver expirado")
    void deveRecusarCupomExpirado() {
        // Arrange
        Cupom cupomVencido = new Cupom(2L, "NATAL20", 20.0, 100.0, 100.0, LocalDate.now().minusDays(1), true);
        when(cupomRepository.findByCodigo("NATAL20")).thenReturn(Optional.of(cupomVencido));

        // Act & Assert
        RegraNegocioException ex = assertThrows(
                RegraNegocioException.class,
                () -> cupomService.aplicarCupom("NATAL20", 250.0)
        );

        assertEquals("Este cupom está expirado.", ex.getMessage());
    }

    @Test
    @DisplayName("RN04 - Deve lançar RegraNegocioException quando o valor da compra for menor que o mínimo exigido")
    void deveRecusarCompraAbaixoDoValorMinimoDoCupom() {
        // Arrange
        Cupom cupomComMinimo = new Cupom(3L, "VIP30", 30.0, 500.0, 200.0, LocalDate.now().plusDays(10), true);
        when(cupomRepository.findByCodigo("VIP30")).thenReturn(Optional.of(cupomComMinimo));

        // Act & Assert
        assertThrows(
                RegraNegocioException.class,
                () -> cupomService.aplicarCupom("VIP30", 499.90)
        );
    }

    @Test
    @DisplayName("RN05a - Deve aplicar o percentual de desconto normalmente quando não ultrapassar o teto máximo")
    void deveAplicarPercentualDeDescontoSemAtingirTeto() {
        // Arrange: 10% de R$ 300,00 = R$ 30,00 (abaixo do teto de R$ 50,00) -> Valor final esperado: R$ 270,00
        Cupom cupomValido = new Cupom(1L, "ADA10", 10.0, 100.0, 50.0, LocalDate.now().plusDays(5), true);
        when(cupomRepository.findByCodigo("ADA10")).thenReturn(Optional.of(cupomValido));

        // Act
        double valorFinal = cupomService.aplicarCupom("ada10", 300.0);

        // Assert
        assertEquals(270.0, valorFinal, 0.001);
    }

    @Test
    @DisplayName("RN05b - Deve limitar o desconto ao teto máximo (descontoMaximo) quando o percentual ultrapassar o limite")
    void deveLimitarDescontoAoTetoMaximo() {
        // Arrange: 20% de R$ 1.000,00 seria R$ 200,00, mas o teto máximo é R$ 80,00 -> Valor final esperado: R$ 920,00
        Cupom cupomComTeto = new Cupom(4L, "TECH20", 20.0, 200.0, 80.0, LocalDate.now().plusDays(5), true);
        when(cupomRepository.findByCodigo("TECH20")).thenReturn(Optional.of(cupomComTeto));

        // Act
        double valorFinal = cupomService.aplicarCupom("TECH20", 1000.0);

        // Assert
        assertEquals(920.0, valorFinal, 0.001);
    }
}
