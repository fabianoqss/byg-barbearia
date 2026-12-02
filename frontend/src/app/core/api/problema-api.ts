import { HttpErrorResponse } from '@angular/common/http';

export interface ProblemDetail {
  readonly title: string;
  readonly status: number;
  readonly detail?: string;
  readonly errors?: readonly { readonly field: string; readonly message: string }[];
}

export function problemaApi(erro: unknown): Partial<ProblemDetail> {
  if (erro instanceof HttpErrorResponse && erro.error && typeof erro.error === 'object') {
    return erro.error as Partial<ProblemDetail>;
  }

  return {};
}

export function mensagemApi(erro: unknown, alternativa: string): string {
  const detalhe = problemaApi(erro).detail;
  return typeof detalhe === 'string' && detalhe.trim() ? detalhe : alternativa;
}

export function erroConsulta(
  consulta: { error: () => unknown },
  alternativa: string,
): string | null {
  const erro = consulta.error();
  return erro ? mensagemApi(erro, alternativa) : null;
}
