package dev.kalefi.helpdesk.chamado;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ChamadoRepository extends JpaRepository<Chamado, Long> {

    /** Filtros opcionais: null = sem filtro. */
    @Query("""
            select c from Chamado c
            where (:status is null or c.status = :status)
              and (:solicitante is null or c.solicitante = :solicitante)
            """)
    Page<Chamado> buscar(Status status, String solicitante, Pageable pageable);

    long countByStatus(Status status);
}
