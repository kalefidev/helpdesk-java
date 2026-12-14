import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { mensagemDeErro } from '../compartilhado/erro';
import { ChamadosService, PRIORIDADES, Prioridade } from './chamados.service';

@Component({
  selector: 'app-novo',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './novo.html',
})
export class Novo {
  private readonly service = inject(ChamadosService);
  private readonly router = inject(Router);

  protected readonly prioridades = Object.entries(PRIORIDADES) as [Prioridade, string][];
  protected readonly form = inject(NonNullableFormBuilder).group({
    titulo: ['', [Validators.required, Validators.maxLength(120)]],
    descricao: ['', [Validators.required, Validators.maxLength(5000)]],
    prioridade: ['MEDIA' as Prioridade, Validators.required],
  });
  protected readonly erro = signal('');
  protected readonly enviando = signal(false);

  salvar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.enviando.set(true);
    this.service.criar(this.form.getRawValue()).subscribe({
      next: (c) => this.router.navigate(['/chamados', c.id]),
      error: (e) => {
        this.erro.set(mensagemDeErro(e));
        this.enviando.set(false);
      },
    });
  }
}
