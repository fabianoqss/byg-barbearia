import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { AuthService } from './auth.service';

const ROTAS_DE_AUTENTICACAO = new Set(['/api/auth/me', '/api/auth/login']);

export const authInterceptor: HttpInterceptorFn = (requisicao, proximo) => {
  const auth = inject(AuthService);
  const router = inject(Router, { optional: true });

  return proximo(requisicao).pipe(
    catchError((erro: unknown) => {
      if (
        erro instanceof HttpErrorResponse &&
        erro.status === 401 &&
        !ROTAS_DE_AUTENTICACAO.has(requisicao.url)
      ) {
        const autenticado = auth.autenticado();
        auth.limparSessao();
        if (
          autenticado &&
          requisicao.url !== '/api/auth/logout' &&
          router?.routerState.snapshot.root.firstChild?.data['papel']
        ) {
          void router.navigate(['/login'], {
            queryParams: { redirect: router.url },
            replaceUrl: true,
          });
        }
      }
      return throwError(() => erro);
    }),
  );
};
