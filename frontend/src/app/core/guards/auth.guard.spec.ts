import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ChangeDetectionStrategy, Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { BARBEIRO_API, CLIENTE_API } from '../../testing/api.fixtures';
import { autenticar } from '../../testing/componente-http';
import { authGuard } from './auth.guard';

@Component({ template: '', changeDetection: ChangeDetectionStrategy.OnPush })
class PaginaDeTeste {}

describe('authGuard', () => {
  let router: Router;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([
          { path: 'login', component: PaginaDeTeste },
          {
            path: 'meus-agendamentos',
            component: PaginaDeTeste,
            canActivate: [authGuard],
            data: { papel: 'CLIENTE' },
          },
          {
            path: 'painel',
            component: PaginaDeTeste,
            canActivate: [authGuard],
            data: { papel: 'BARBEIRO' },
          },
        ]),
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
    router = TestBed.inject(Router);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('preserva a rota privada completa para um visitante', async () => {
    await RouterTestingHarness.create('/meus-agendamentos?filtro=abertos#lista');
    const resultado = router.parseUrl(router.url);
    expect(resultado.queryParams).toEqual({ redirect: '/meus-agendamentos?filtro=abertos#lista' });
    expect(resultado.root.children['primary'].segments[0].path).toBe('login');
  });

  it.each([
    [CLIENTE_API, '/meus-agendamentos', '/painel'],
    [BARBEIRO_API, '/painel', '/meus-agendamentos'],
  ])('permite seu papel e redireciona um papel diferente', async (usuario, destino, proibido) => {
    autenticar(http, usuario);
    const harness = await RouterTestingHarness.create(destino);
    expect(router.url).toBe(destino);
    await harness.navigateByUrl(proibido);
    expect(router.url).toBe(destino);
  });
});
