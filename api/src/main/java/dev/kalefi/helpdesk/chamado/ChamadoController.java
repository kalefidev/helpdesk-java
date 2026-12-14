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
                                              @PageableDefault(sort = "criadoEm", direction = Sort.Direction.DESC) Pageable pageable) {
        return new PagedModel<>(service.listar(status, null, pageable).map(ChamadoResposta::de));
    }

    @GetMapping("/{id}")
    public ChamadoResposta buscar(@PathVariable Long id) {
        return ChamadoResposta.de(service.buscar(id));
    }

    @PatchMapping("/{id}/status")
    public ChamadoResposta mudarStatus(@PathVariable Long id, @Valid @RequestBody MudancaStatus mudanca) {
        return ChamadoResposta.de(service.mudarStatus(id, mudanca.status()));
    }

    @PostMapping("/{id}/comentarios")
    public ResponseEntity<ComentarioResposta> comentar(@PathVariable Long id, @Valid @RequestBody NovoComentario novo,
                                                       Authentication auth) {
        var comentario = service.comentar(id, novo.texto(), auth.getName());
        return ResponseEntity.status(201).body(ComentarioResposta.de(comentario));
    }

    @GetMapping("/{id}/comentarios")
    public List<ComentarioResposta> comentarios(@PathVariable Long id) {
        return service.comentarios(id).stream().map(ComentarioResposta::de).toList();
    }
}
