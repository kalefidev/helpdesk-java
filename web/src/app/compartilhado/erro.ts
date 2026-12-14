import { HttpErrorResponse } from '@angular/common/http';

/** Extrai a mensagem do Problem Details da API. */
export function mensagemDeErro(erro: unknown): string {
  if (erro instanceof HttpErrorResponse) {
    if (erro.status === 0) return 'Não foi possível falar com a API.';
    return erro.error?.detail ?? `Erro ${erro.status}.`;
  }
  return 'Erro inesperado.';
}
