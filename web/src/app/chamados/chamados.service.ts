import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';

export type Status = 'ABERTO' | 'EM_ATENDIMENTO' | 'RESOLVIDO' | 'FECHADO';
export type Prioridade = 'BAIXA' | 'MEDIA' | 'ALTA' | 'CRITICA';

export interface Chamado {
  id: number;
  titulo: string;
  descricao: string;
  prioridade: Prioridade;
  status: Status;
  solicitante: string;
  criadoEm: string;
  atualizadoEm: string;
  prazoSla: string;
  slaVencido: boolean;
}

export interface Comentario {
  id: number;
  autor: string;
  texto: string;
  criadoEm: string;
}

export interface Pagina<T> {
  content: T[];
  page: { size: number; number: number; totalElements: number; totalPages: number };
}

export interface NovoChamado {
  titulo: string;
  descricao: string;
  prioridade: Prioridade;
}

export const STATUS: Record<Status, string> = {
  ABERTO: 'Aberto',
  EM_ATENDIMENTO: 'Em atendimento',
  RESOLVIDO: 'Resolvido',
  FECHADO: 'Fechado',
};

export const PRIORIDADES: Record<Prioridade, string> = {
  BAIXA: 'Baixa (72h)',
  MEDIA: 'Média (24h)',
  ALTA: 'Alta (8h)',
  CRITICA: 'Crítica (4h)',
};

const ORDEM = Object.keys(STATUS) as Status[];

/** Próximo status do fluxo linear, ou null se o chamado já está fechado. */
export function proximoStatus(atual: Status): Status | null {
  return ORDEM[ORDEM.indexOf(atual) + 1] ?? null;
}

export type SituacaoSla = 'vencido' | 'vencendo' | 'ok' | 'encerrado';

const ALERTA_MS = 2 * 60 * 60 * 1000;

/** "vencendo" = faltam menos de 2h para o prazo de um chamado ainda em andamento. */
export function situacaoSla(c: Chamado, agora = new Date()): SituacaoSla {
  if (c.status === 'RESOLVIDO' || c.status === 'FECHADO') return 'encerrado';
  if (c.slaVencido) return 'vencido';
  return new Date(c.prazoSla).getTime() - agora.getTime() < ALERTA_MS ? 'vencendo' : 'ok';
}

@Injectable({ providedIn: 'root' })
export class ChamadosService {
  private readonly http = inject(HttpClient);
  private readonly url = '/api/chamados';

  listar(status: Status | '', pagina: number, tamanho = 10) {
    let params = new HttpParams().set('page', pagina).set('size', tamanho);
    if (status) params = params.set('status', status);
    return this.http.get<Pagina<Chamado>>(this.url, { params });
  }

  buscar(id: number) {
    return this.http.get<Chamado>(`${this.url}/${id}`);
  }

  criar(novo: NovoChamado) {
    return this.http.post<Chamado>(this.url, novo);
  }

  mudarStatus(id: number, status: Status) {
    return this.http.patch<Chamado>(`${this.url}/${id}/status`, { status });
  }

  comentarios(id: number) {
    return this.http.get<Comentario[]>(`${this.url}/${id}/comentarios`);
  }

  comentar(id: number, texto: string) {
    return this.http.post<Comentario>(`${this.url}/${id}/comentarios`, { texto });
  }
}
