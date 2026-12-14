import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';

export type Papel = 'SOLICITANTE' | 'TECNICO';

export interface Sessao {
  login: string;
  token: string;
  papel: Papel;
  expiraEm: string;
}

const CHAVE = 'helpdesk.sessao';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly sessao = signal<Sessao | null>(lerSessao());

  readonly usuario = computed(() => this.sessao()?.login ?? null);
  readonly papel = computed(() => this.sessao()?.papel ?? null);
  readonly ehTecnico = computed(() => this.papel() === 'TECNICO');

  token(): string | null {
    const s = this.sessao();
    if (s && new Date(s.expiraEm) <= new Date()) {
      this.limpar();
      return null;
    }
    return s?.token ?? null;
  }

  logado(): boolean {
    return this.token() !== null;
  }

  entrar(login: string, senha: string): Observable<unknown> {
    return this.http
      .post<Omit<Sessao, 'login'>>('/api/auth/login', { login, senha })
      .pipe(tap((r) => this.salvar({ ...r, login })));
  }

  sair(): void {
    this.limpar();
    this.router.navigate(['/login']);
  }

  private salvar(s: Sessao): void {
    localStorage.setItem(CHAVE, JSON.stringify(s));
    this.sessao.set(s);
  }

  private limpar(): void {
    localStorage.removeItem(CHAVE);
    this.sessao.set(null);
  }
}

function lerSessao(): Sessao | null {
  try {
    return JSON.parse(localStorage.getItem(CHAVE) ?? 'null');
  } catch {
    return null;
  }
}
