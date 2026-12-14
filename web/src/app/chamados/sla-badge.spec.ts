import { TestBed } from '@angular/core/testing';
import { Chamado } from './chamados.service';
import { SlaBadge } from './sla-badge';

describe('SlaBadge', () => {
  function renderizar(c: Partial<Chamado>): HTMLElement {
    const fixture = TestBed.createComponent(SlaBadge);
    fixture.componentRef.setInput('chamado', {
      status: 'ABERTO',
      slaVencido: false,
      prazoSla: new Date(Date.now() + 24 * 3600_000).toISOString(),
      ...c,
    });
    fixture.detectChanges();
    return fixture.nativeElement.querySelector('.badge');
  }

  it('mostra "SLA vencido" em vermelho', () => {
    const badge = renderizar({ slaVencido: true });
    expect(badge.textContent).toContain('SLA vencido');
    expect(badge.classList).toContain('vencido');
  });

  it('avisa quando faltam menos de 2h', () => {
    const badge = renderizar({ prazoSla: new Date(Date.now() + 30 * 60_000).toISOString() });
    expect(badge.textContent).toContain('SLA vencendo');
    expect(badge.classList).toContain('badge');
  });
});
