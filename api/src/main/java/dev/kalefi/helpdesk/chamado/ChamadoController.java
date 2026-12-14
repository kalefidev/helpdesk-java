package dev.kalefi.helpdesk.chamado;

import dev.kalefi.helpdesk.chamado.ChamadoDtos.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/chamados")
public class ChamadoController {

    private final ChamadoService service;

    public ChamadoController(ChamadoService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ChamadoResposta> criar(@Valid @RequestBody NovoChamado novo, Authentication auth) {
        Chamado chamado = service.criar(novo, auth.getName());
        return ResponseEntity.created(URI.create("/chamados/" + chamado.getId())).body(ChamadoResposta.de(chamado));
    }

    @GetMapping
    public PagedModel<ChamadoResposta> listar(@RequestParam(required = false) Status status,
                                              @PageableDefault(sort = "criadoEm", direction = Sort.Direction.DESC) Pageable pageable,
                                              Authentication auth) {
        return new PagedModel<>(service.listar(status, dono(auth), pageable).map(ChamadoResposta::de));
    }

    @GetMapping("/{id}")
    public ChamadoResposta buscar(@PathVariable Long id, Authentication auth) {
        return ChamadoResposta.de(service.buscar(id, dono(auth)));
    }

    @PatchMapping("/{id}/status")
    public ChamadoResposta mudarStatus(@PathVariable Long id, @Valid @RequestBody MudancaStatus mudanca) {
        return ChamadoResposta.de(service.mudarStatus(id, mudanca.status()));
    }

    @PostMapping("/{id}/comentarios")
    public ResponseEntity<ComentarioResposta> comentar(@PathVariable Long id, @Valid @RequestBody NovoComentario novo,
                                                       Authentication auth) {
        var comentario = service.comentar(id, novo.texto(), auth.getName(), dono(auth));
        return ResponseEntity.status(201).body(ComentarioResposta.de(comentario));
    }

    @GetMapping("/{id}/comentarios")
    public List<ComentarioResposta> comentarios(@PathVariable Long id, Authentication auth) {
        return service.comentarios(id, dono(auth)).stream().map(ComentarioResposta::de).toList();
    }

    /** Solicitante só enxerga os próprios chamados; técnico enxerga todos (null = sem filtro). */
    private static String dono(Authentication auth) {
        boolean tecnico = auth.getAuthorities().stream().anyMatch(a -> "ROLE_TECNICO".equals(a.getAuthority()));
        return tecnico ? null : auth.getName();
    }
}
