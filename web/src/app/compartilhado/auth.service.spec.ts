import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { authInterceptor } from './auth.interceptor';
import { AuthService } from './auth.service';

describe('AuthService + interceptor', () => {
  let auth: AuthService;
  let http: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    auth = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('guarda a sessão e envia o token nas chamadas seguintes', () => {
    auth.entrar('bruno', 'senha123').subscribe();
    http.expectOne('/api/auth/login').flush({ token: 'abc', papel: 'TECNICO', expiraEm: '2999-01-01T00:00:00Z' });

    expect(auth.usuario()).toBe('bruno');
    expect(auth.ehTecnico()).toBe(true);

    TestBed.inject(HttpClient).get('/api/chamados').subscribe();
    expect(http.expectOne('/api/chamados').request.headers.get('Authorization')).toBe('Bearer abc');
  });

  it('descarta token expirado', () => {
    localStorage.setItem(
      'helpdesk.sessao',
      JSON.stringify({ login: 'ana', token: 'velho', papel: 'SOLICITANTE', expiraEm: '2000-01-01T00:00:00Z' }),
    );
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({ providers: [provideRouter([]), provideHttpClient()] });
    expect(TestBed.inject(AuthService).logado()).toBe(false);
  });
});
