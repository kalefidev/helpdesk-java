import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../compartilhado/auth.service';
import { mensagemDeErro } from '../compartilhado/erro';
import { Chamado, ChamadosService, Comentario, PRIORIDADES, STATUS, proximoStatus } from './chamados.service';
import { SlaBadge } from './sla-badge';

@Component({
  selector: 'app-detalhe',
  imports: [RouterLink, DatePipe, ReactiveFormsModule, SlaBadge],
  templateUrl: './detalhe.html',
})
export class Detalhe implements OnInit {
  private readonly service = inject(ChamadosService);
  protected readonly auth = inject(AuthService);

  /** Vem da rota (:id) via withComponentInputBinding. */
  readonly id = input.required<string>();

  protected readonly STATUS = STATUS;
  protected readonly PRIORIDADES = PRIORIDADES;
  protected readonly chamado = signal<Chamado | null>(null);
  protected readonly comentarios = signal<Comentario[]>([]);
  protected readonly erro = signal('');
  protected readonly proximo = computed(() => {
    const c = this.chamado();
    return c ? proximoStatus(c.status) : null;
  });
  protected readonly form = inject(NonNullableFormBuilder).group({
    texto: ['', [Validators.required, Validators.maxLength(2000)]],
  });

  ngOnInit(): void {
    const id = Number(this.id());
    this.service.buscar(id).subscribe({ next: (c) => this.chamado.set(c), error: (e) => this.erro.set(mensagemDeErro(e)) });
    this.service.comentarios(id).subscribe({ next: (c) => this.comentarios.set(c), error: () => {} });
  }

  avancar(): void {
    const c = this.chamado();
    const proximo = this.proximo();
    if (!c || !proximo) return;
    this.service.mudarStatus(c.id, proximo).subscribe({
      next: (atualizado) => {
        this.chamado.set(atualizado);
        this.erro.set('');
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  comentar(): void {
    const c = this.chamado();
    if (!c || this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.service.comentar(c.id, this.form.getRawValue().texto.trim()).subscribe({
      next: (novo) => {
        this.comentarios.update((lista) => [...lista, novo]);
        this.form.reset();
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }
}
