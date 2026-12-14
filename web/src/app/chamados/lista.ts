import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../compartilhado/auth.service';
import { mensagemDeErro } from '../compartilhado/erro';
import { Chamado, ChamadosService, PRIORIDADES, STATUS, Status } from './chamados.service';
import { SlaBadge } from './sla-badge';

@Component({
  selector: 'app-lista',
  imports: [RouterLink, DatePipe, SlaBadge],
  templateUrl: './lista.html',
})
export class Lista {
  private readonly service = inject(ChamadosService);
  protected readonly auth = inject(AuthService);

  protected readonly statusOpcoes = Object.entries(STATUS) as [Status, string][];
  protected readonly STATUS = STATUS;
  protected readonly PRIORIDADES = PRIORIDADES;

  protected readonly filtro = signal<Status | ''>('');
  protected readonly pagina = signal(0);
  protected readonly totalPaginas = signal(0);
  protected readonly chamados = signal<Chamado[]>([]);
  protected readonly carregando = signal(true);
  protected readonly erro = signal('');

  constructor() {
    this.carregar();
  }

  filtrar(status: string): void {
    this.filtro.set(status as Status | '');
    this.irPara(0);
  }

  irPara(pagina: number): void {
    this.pagina.set(pagina);
    this.carregar();
  }

  private carregar(): void {
    this.carregando.set(true);
    this.service.listar(this.filtro(), this.pagina()).subscribe({
      next: (p) => {
        this.chamados.set(p.content);
        this.totalPaginas.set(p.page.totalPages);
        this.erro.set('');
        this.carregando.set(false);
      },
      error: (e) => {
        this.erro.set(mensagemDeErro(e));
        this.carregando.set(false);
      },
    });
  }
}
