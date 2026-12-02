import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Papel } from '../../shared/models/usuario';
import { AuthService } from '../auth/auth.service';
import { inicioDoPapel } from '../auth/destino-sessao';

export const authGuard: CanActivateFn = (rota, estado) => {
  const papel = inject(AuthService).papel();
  const router = inject(Router);
  const papelPermitido: Papel = rota.data['papel'];

  if (!papel) {
    return router.createUrlTree(['/login'], { queryParams: { redirect: estado.url } });
  }

  return papel === papelPermitido || router.parseUrl(inicioDoPapel(papel));
};
