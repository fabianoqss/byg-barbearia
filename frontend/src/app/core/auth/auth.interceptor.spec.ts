import {
  HttpClient,
  HttpErrorResponse,
  provideHttpClient,
  withInterceptors,
} from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { vi } from 'vitest';
import { AuthService } from './auth.service';
import { authInterceptor } from './auth.interceptor';

const USUARIO_RESPONSE = {
  id: 17,
  name: 'Fabiano',
  email: 'fabiano@example.com',
  role: 'CUSTOMER' as const,
};

@Component({ template: '' })
class PaginaDeTeste {}

describe('authInterceptor', () => {
  let auth: AuthService;
  let http: HttpTestingController;
  let cliente: HttpClient;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        provideRouter([
          { path: 'agendar', component: PaginaDeTeste },
          { path: 'meus-agendamentos', component: PaginaDeTeste, data: { papel: 'CLIENTE' } },
          { path: 'login', component: PaginaDeTeste },
        ]),
        AuthService,
      ],
    });
    auth = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
    cliente = TestBed.inject(HttpClient);
  });

  afterEach(() => http.verify());

  function autenticar(): void {
    auth
      .login({ identificador: 'fabiano@example.com', senha: 'senha', manterConectado: false })
      .subscribe();
    http.expectOne('/api/auth/login').flush(USUARIO_RESPONSE);
  }

  it('limpa a sessão em 401 de recursos, preservando erros de login e sessão', () => {
    autenticar();
    cliente.get('/api/auth/me').subscribe({ error: () => undefined });
    http
      .expectOne('/api/auth/me')
      .flush({ title: 'Unauthorized', status: 401 }, { status: 401, statusText: 'Unauthorized' });
    expect(auth.autenticado()).toBe(true);

    cliente.post('/api/auth/login', 'username=x').subscribe({ error: () => undefined });
    http
      .expectOne('/api/auth/login')
      .flush({ title: 'Unauthorized', status: 401 }, { status: 401, statusText: 'Unauthorized' });
    expect(auth.autenticado()).toBe(true);

    cliente.get('/api/appointments/me').subscribe({ error: () => undefined });
    http
      .expectOne('/api/appointments/me')
      .flush({ title: 'Unauthorized', status: 401 }, { status: 401, statusText: 'Unauthorized' });

    expect(auth.usuario()).toBeNull();
    expect(auth.autenticado()).toBe(false);
  });

  it('limpa a sessão em 401 de logout sem redirecionar na rota protegida', async () => {
    autenticar();
    const harness = await RouterTestingHarness.create('/meus-agendamentos');
    const router = TestBed.inject(Router);
    const navegar = vi.spyOn(router, 'navigate');
    const receberErro = vi.fn();
    auth.logout().subscribe({ error: receberErro });

    http.expectOne('/api/auth/logout').flush(null, { status: 401, statusText: 'Unauthorized' });
    await harness.fixture.whenStable();

    expect(receberErro).toHaveBeenCalledWith(expect.any(HttpErrorResponse));
    expect(auth.usuario()).toBeNull();
    expect(navegar).not.toHaveBeenCalled();
    expect(router.url).toBe('/meus-agendamentos');
  });

  it.each([
    ['/agendar', '/agendar'],
    ['/meus-agendamentos?periodo=atual', '/login?redirect=%2Fmeus-agendamentos%3Fperiodo%3Datual'],
  ])('trata 401 de recurso na rota %s', async (origem, destino) => {
    autenticar();
    const harness = await RouterTestingHarness.create(origem);
    const receberErro = vi.fn();
    cliente.get('/api/appointments/me').subscribe({ error: receberErro });

    http.expectOne('/api/appointments/me').flush(null, { status: 401, statusText: 'Unauthorized' });
    await harness.fixture.whenStable();

    expect(receberErro).toHaveBeenCalledWith(expect.any(HttpErrorResponse));
    expect(auth.usuario()).toBeNull();
    expect(TestBed.inject(Router).url).toBe(destino);
  });
});
