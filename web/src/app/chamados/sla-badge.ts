import { Component, computed, input } from '@angular/core';
import { Chamado, situacaoSla } from './chamados.service';

const ROTULOS = { vencido: 'SLA vencido', vencendo: 'SLA vencendo', ok: 'No prazo', encerrado: 'Encerrado' };

@Component({
  selector: 'app-sla-badge',
  template: `<span class="badge" [class]="situacao()">{{ rotulo() }}</span>`,
})
export class SlaBadge {
  readonly chamado = input.required<Chamado>();
  protected readonly situacao = computed(() => situacaoSla(this.chamado()));
  protected readonly rotulo = computed(() => ROTULOS[this.situacao()]);
}
