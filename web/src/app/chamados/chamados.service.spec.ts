import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Chamado, ChamadosService, proximoStatus, situacaoSla } from './chamados.service';

const chamado = (mudancas: Partial<Chamado> = {}): Chamado => ({
  id: 1,
  titulo: 'Impressora parada',
  descricao: 'Erro de papel',
  prioridade: 'ALTA',
  status: 'ABERTO',
  solicitante: 'ana',
  criadoEm: '2026-01-01T10:00:00Z',
  atualizadoEm: '2026-01-01T10:00:00Z',
  prazoSla: '2026-01-01T18:00:00Z',
  slaVencido: false,
  ...mudancas,
});

describe('ChamadosService', () => {
  let service: ChamadosService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(ChamadosService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('lista com paginação e filtro de status', () => {
    service.listar('ABERTO', 2).subscribe();
    const req = http.expectOne((r) => r.url === '/api/chamados');
    expect(req.request.params.get('page')).toBe('2');
    expect(req.request.params.get('size')).toBe('10');
    expect(req.request.params.get('status')).toBe('ABERTO');
    req.flush({ content: [], page: { size: 10, number: 2, totalElements: 0, totalPages: 0 } });
  });

  it('não envia status quando o filtro é "todos"', () => {
    service.listar('', 0).subscribe();
    const req = http.expectOne((r) => r.url === '/api/chamados');
    expect(req.request.params.has('status')).toBe(false);
    req.flush({ content: [], page: { size: 10, number: 0, totalElements: 0, totalPages: 0 } });
  });

  it('muda o status com PATCH', () => {
    service.mudarStatus(7, 'EM_ATENDIMENTO').subscribe();
    const req = http.expectOne('/api/chamados/7/status');
    expect(req.request.method).toBe('PATCH');
    expect(req.request.body).toEqual({ status: 'EM_ATENDIMENTO' });
    req.flush(chamado({ id: 7, status: 'EM_ATENDIMENTO' }));
  });
});

describe('regras de status e SLA', () => {
  it('segue o fluxo linear', () => {
    expect(proximoStatus('ABERTO')).toBe('EM_ATENDIMENTO');
    expect(proximoStatus('EM_ATENDIMENTO')).toBe('RESOLVIDO');
    expect(proximoStatus('RESOLVIDO')).toBe('FECHADO');
    expect(proximoStatus('FECHADO')).toBeNull();
  });

  it('classifica o SLA', () => {
    const agora = new Date('2026-01-01T15:00:00Z');
    expect(situacaoSla(chamado(), agora)).toBe('ok');
    expect(situacaoSla(chamado({ prazoSla: '2026-01-01T16:30:00Z' }), agora)).toBe('vencendo');
    expect(situacaoSla(chamado({ slaVencido: true }), agora)).toBe('vencido');
    expect(situacaoSla(chamado({ status: 'RESOLVIDO', slaVencido: true }), agora)).toBe('encerrado');
  });
});
