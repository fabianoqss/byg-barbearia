import { inject } from '@angular/core';
import { CanMatchFn, RedirectCommand, Router, UrlTree } from '@angular/router';
import { TokenTelegramPendenteService } from './token-telegram-pendente.service';

export const capturarTokenTelegram: CanMatchFn = () => {
  const url = inject(Router).currentNavigation()?.initialUrl;
  if (!url?.queryParamMap.has('vincular')) {
    return true;
  }

  const tokens = url.queryParamMap.getAll('vincular');
  if (tokens.length === 1) {
    inject(TokenTelegramPendenteService).salvar(tokens[0]);
  }

  const parametros = { ...url.queryParams };
  delete parametros['vincular'];
  return new RedirectCommand(new UrlTree(url.root, parametros, url.fragment), {
    replaceUrl: true,
    onSameUrlNavigation: 'reload',
  });
};
