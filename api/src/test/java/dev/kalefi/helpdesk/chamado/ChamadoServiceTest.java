package dev.kalefi.helpdesk.chamado;

import dev.kalefi.helpdesk.chamado.ChamadoDtos.NovoChamado;
import dev.kalefi.helpdesk.comentario.ComentarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChamadoServiceTest {

    @Mock
    ChamadoRepository chamados;
    @Mock
    ComentarioRepository comentarios;
    @Mock
    org.springframework.context.ApplicationEventPublisher eventos;
    @InjectMocks
    ChamadoService service;

    @Test
    void criaChamadoAbertoComSlaDaPrioridade() {
        when(chamados.save(any())).thenAnswer(i -> i.getArgument(0));

        Chamado chamado = service.criar(new NovoChamado("VPN caiu", "Sem acesso", Prioridade.CRITICA), "ana");

        assertThat(chamado.getStatus()).isEqualTo(Status.ABERTO);
        assertThat(chamado.getSolicitante()).isEqualTo("ana");
        assertThat(Duration.between(chamado.getCriadoEm(), chamado.getPrazoSla())).isEqualTo(Duration.ofHours(4));
    }

    @Test
    void mudaStatusNaOrdemDoFluxo() {
        when(chamados.findById(1L)).thenReturn(Optional.of(chamado()));

        assertThat(service.mudarStatus(1L, Status.EM_ATENDIMENTO).getStatus()).isEqualTo(Status.EM_ATENDIMENTO);
    }

    @Test
    void recusaTransicaoForaDoFluxo() {
        when(chamados.findById(1L)).thenReturn(Optional.of(chamado()));

        assertThatThrownBy(() -> service.mudarStatus(1L, Status.FECHADO))
                .isInstanceOf(TransicaoInvalidaException.class);
    }

    @Test
    void chamadoInexistenteLancaNaoEncontrado() {
        when(chamados.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscar(9L, null)).isInstanceOf(NaoEncontradoException.class);
    }

    @Test
    void slaVenceSoEnquantoEmAndamento() {
        Instant criado = Instant.parse("2026-01-01T10:00:00Z");
        Chamado chamado = new Chamado("t", "d", Prioridade.ALTA, "ana", criado);
        Instant depoisDoPrazo = criado.plus(Duration.ofHours(9));

        assertThat(chamado.slaVencido(depoisDoPrazo)).isTrue();
        chamado.mudarStatus(Status.EM_ATENDIMENTO, criado);
        chamado.mudarStatus(Status.RESOLVIDO, criado);
        assertThat(chamado.slaVencido(depoisDoPrazo)).isFalse();
    }

    @Test
    void solicitanteNaoVeChamadoDeOutro() {
        when(chamados.findById(1L)).thenReturn(Optional.of(chamado()));

        assertThatThrownBy(() -> service.buscar(1L, "carla")).isInstanceOf(AccessDeniedException.class);
        assertThat(service.buscar(1L, "ana").getSolicitante()).isEqualTo("ana");
    }

    private static Chamado chamado() {
        return new Chamado("Impressora", "Sem toner", Prioridade.BAIXA, "ana", Instant.now());
    }
}
