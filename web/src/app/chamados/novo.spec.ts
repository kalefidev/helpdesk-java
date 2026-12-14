import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Router, provideRouter } from '@angular/router';
import { Novo } from './novo';

describe('Novo chamado', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [Novo],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  function montar() {
    const fixture = TestBed.createComponent(Novo);
    fixture.detectChanges();
    const el: HTMLElement = fixture.nativeElement;
    const preencher = (id: string, valor: string) => {
      const campo = el.querySelector<HTMLInputElement>(`#${id}`)!;
      campo.value = valor;
      campo.dispatchEvent(new Event('input'));
    };
    const enviar = () => {
      el.querySelector('form')!.dispatchEvent(new Event('submit'));
      fixture.detectChanges();
    };
    return { el, preencher, enviar };
  }

  it('não envia formulário inválido e mostra os erros', () => {
    const { el, enviar } = montar();
    enviar();
    http.expectNone('/api/chamados');
    expect(el.textContent).toContain('Informe um título');
    expect(el.textContent).toContain('Descreva o problema');
  });

  it('cria o chamado e abre o detalhe', () => {
    const navegar = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    const { preencher, enviar } = montar();
    preencher('titulo', 'Sem internet');
    preencher('descricao', 'O Wi-Fi caiu na sala 3');
    enviar();

    const req = http.expectOne('/api/chamados');
    expect(req.request.body).toEqual({ titulo: 'Sem internet', descricao: 'O Wi-Fi caiu na sala 3', prioridade: 'MEDIA' });
    req.flush({ id: 42 });
    expect(navegar).toHaveBeenCalledWith(['/chamados', 42]);
  });
});
