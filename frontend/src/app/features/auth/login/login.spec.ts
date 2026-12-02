import { HttpTestingController } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { BARBEIRO_API, CLIENTE_API, EXPEDIENTE_API } from '../../../testing/api.fixtures';
import {
  clicar,
  configurarComponenteHttp,
  navegacaoConcluida,
  preencherCampo,
  renderizar,
} from '../../../testing/componente-http';

describe('Login', () => {
  let http: HttpTestingController;
  let harness: RouterTestingHarness;
  let elemento: HTMLElement;

  beforeEach(() => {
    http = configurarComponenteHttp();
  });

  afterEach(() => http.verify());

  async function abrir(url = '/login'): Promise<void> {
    harness = await RouterTestingHarness.create(url);
    elemento = harness.routeNativeElement!;
  }

  async function enviar(): Promise<void> {
    preencherCampo(elemento, 'login', '+55 (83) 91234-5678');
    preencherCampo(elemento, 'senha', 'segredo123');
    clicar(elemento, 'button[type="submit"]');
    await renderizar(harness);
  }

  it('alterna a visibilidade da senha', async () => {
    await abrir();
    const campo = elemento.querySelector<HTMLInputElement>('#senha')!;
    expect(campo.type).toBe('password');
    clicar(elemento, 'button[aria-pressed]');
    await renderizar(harness);
    expect(campo.type).toBe('text');
    expect(elemento.querySelector('button[aria-pressed]')?.getAttribute('aria-label')).toBe(
      'Ocultar senha',
    );
  });

  it('valida campos obrigatórios antes de chamar a API', async () => {
    await abrir();
    clicar(elemento, 'button[type="submit"]');
    await renderizar(harness);
    expect(elemento.querySelector('#login-erro')?.textContent).toContain(
      'Informe seu e-mail ou telefone.',
    );
    expect(elemento.querySelector('#senha-erro')?.textContent).toContain('Informe sua senha.');
    http.expectNone('/api/auth/login');
  });

  it('normaliza o telefone e mostra o detalhe em credenciais recusadas', async () => {
    await abrir();
    await enviar();
    const req = http.expectOne('/api/auth/login');
    expect(new URLSearchParams(req.request.body).get('username')).toBe('83912345678');
    req.flush(
      { title: 'Acesso negado', status: 401, detail: 'Credenciais inválidas.' },
      { status: 401, statusText: 'Unauthorized' },
    );
    await renderizar(harness);
    expect(elemento.querySelector('[aria-live]')?.textContent).toContain('Credenciais inválidas.');
  });

  it('envia o barbeiro ao painel quando o redirecionamento é externo', async () => {
    await abrir('/login?redirect=%2F%2Fexample.com');
    await enviar();
    const navegacao = navegacaoConcluida();
    http.expectOne('/api/auth/login').flush(BARBEIRO_API);
    await navegacao;
    await renderizar(harness);
    expect(TestBed.inject(Router).url).toBe('/painel');
    http.expectOne('/api/business-hours').flush(EXPEDIENTE_API);
    await renderizar(harness);
    http.expectOne((req) => req.url === '/api/appointments/barber').flush([]);
  });

  it('envia o cliente a meus agendamentos quando não há redirecionamento', async () => {
    await abrir();
    await enviar();
    const navegacao = navegacaoConcluida();
    http.expectOne('/api/auth/login').flush(CLIENTE_API);
    await navegacao;
    await renderizar(harness);
    expect(TestBed.inject(Router).url).toBe('/meus-agendamentos');
    http.expectOne('/api/business-hours').flush(EXPEDIENTE_API);
    http.expectOne('/api/appointments/me').flush([]);
  });
});
