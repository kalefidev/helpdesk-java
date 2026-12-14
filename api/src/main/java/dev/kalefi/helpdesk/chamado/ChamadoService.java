package dev.kalefi.helpdesk.chamado;

import dev.kalefi.helpdesk.chamado.ChamadoDtos.NovoChamado;
import dev.kalefi.helpdesk.comentario.Comentario;
import dev.kalefi.helpdesk.comentario.ComentarioRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@Transactional
public class ChamadoService {

    private final ChamadoRepository chamados;
    private final ComentarioRepository comentarios;

    public ChamadoService(ChamadoRepository chamados, ComentarioRepository comentarios) {
        this.chamados = chamados;
        this.comentarios = comentarios;
    }

    public Chamado criar(NovoChamado novo, String solicitante) {
        return chamados.save(new Chamado(novo.titulo(), novo.descricao(), novo.prioridade(), solicitante, Instant.now()));
    }

    @Transactional(readOnly = true)
    public Page<Chamado> listar(Status status, String solicitante, Pageable pageable) {
        return chamados.buscar(status, solicitante, pageable);
    }

    /** @param dono login do solicitante que só pode ver os seus; null = técnico, vê todos. */
    @Transactional(readOnly = true)
    public Chamado buscar(Long id, String dono) {
        Chamado chamado = chamados.findById(id).orElseThrow(() -> new NaoEncontradoException(id));
        if (dono != null && !dono.equals(chamado.getSolicitante())) {
            throw new AccessDeniedException("Chamado de outro solicitante");
        }
        return chamado;
    }

    public Chamado mudarStatus(Long id, Status novo) {
        Chamado chamado = buscar(id, null);
        chamado.mudarStatus(novo, Instant.now());
        return chamado;
    }

    public Comentario comentar(Long id, String texto, String autor, String dono) {
        return comentarios.save(new Comentario(buscar(id, dono), autor, texto, Instant.now()));
    }

    @Transactional(readOnly = true)
    public List<Comentario> comentarios(Long id, String dono) {
        buscar(id, dono);
        return comentarios.findByChamadoIdOrderByCriadoEmAsc(id);
    }
}
