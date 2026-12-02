import { HttpTestingController } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { CLIENTE_API, EXPEDIENTE_API } from '../../../testing/api.fixtures';
import {
  clicar,
  configurarComponenteHttp,
  navegacaoConcluida,
  preencherCampo,
  renderizar,
} from '../../../testing/componente-http';

describe('Cadastro', () => {
  let http: HttpTestingController;
  let harness: RouterTestingHarness;
  let elemento: HTMLElement;
  const cliente = { id: 16, name: 'Ana Lima', email: 'ana@example.com', phone: '83912345678' };

  beforeEach(async () => {
    http = configurarComponenteHttp();
    harness = await RouterTestingHarness.create('/cadastro?redirect=%2Fagendar');
    elemento = harness.routeNativeElement!;
  });

  afterEach(() => http.verify());

  async function enviar(confirmacao = 'segredo123'): Promise<void> {
    for (const [id, valor] of Object.entries({
      nome: 'Ana Lima',
      email: 'ana@example.com',
      telefone: '(83) 91234-5678',
      senha: 'segredo123',
      confirmacao,
    })) {
      preencherCampo(elemento, id, valor);
    }
    clicar(elemento, 'button[type="submit"]');
    await renderizar(harness);
  }

  function criarCliente(): void {
    const req = http.expectOne({ method: 'POST', url: '/api/customers' });
    expect(req.request.body).toEqual({
      name: 'Ana Lima',
      email: 'ana@example.com',
      phone: '83912345678',
      password: 'segredo123',
    });
    req.flush(cliente, { status: 201, statusText: 'Created' });
  }

  it('valida a confirmação de senha antes da solicitação', async () => {
    expect(elemento.querySelector('#nome')?.hasAttribute('aria-describedby')).toBe(false);
    expect(elemento.querySelector('#telefone')?.getAttribute('aria-describedby')).toBe(
      'telefone-dica',
    );
    await enviar('outra-senha');
    http.expectNone('/api/customers');
    expect(elemento.querySelector('#confirmacao-erro')?.textContent).toContain(
      'As senhas devem ser iguais.',
    );
    expect(elemento.querySelector('#confirmacao')?.getAttribute('aria-describedby')).toBe(
      'confirmacao-erro',
    );
  });

  it('envia telefone só com dígitos e entra com as mesmas credenciais', async () => {
    await enviar();
    criarCliente();
    const login = http.expectOne({ method: 'POST', url: '/api/auth/login' });
    expect(Object.fromEntries(new URLSearchParams(login.request.body))).toEqual({
      username: 'ana@example.com',
      password: 'segredo123',
      'remember-me': 'false',
    });
    const navegacao = navegacaoConcluida();
    login.flush(CLIENTE_API);
    await navegacao;
    await renderizar(harness);
    expect(TestBed.inject(Router).url).toBe('/agendar');
    http.expectOne('/api/offerings').flush([]);
    http.expectOne('/api/barbers').flush([]);
    http.expectOne('/api/business-hours').flush({
      timeZone: 'America/Recife',
      slotMinutes: 30,
      bookingWindowDays: 30,
      days: [],
      breaks: [],
    });
  });

  it('leva errors da API aos campos correspondentes', async () => {
    await enviar();
    http.expectOne('/api/customers').flush(
      {
        title: 'Validação',
        status: 400,
        errors: [{ field: 'phone', message: 'Telefone inválido.' }],
      },
      { status: 400, statusText: 'Bad Request' },
    );
    await renderizar(harness);
    expect(elemento.querySelector('#telefone-erro')?.textContent).toContain('Telefone inválido.');
    expect(elemento.querySelector('#telefone')?.getAttribute('aria-invalid')).toBe('true');
    expect(elemento.querySelector('#telefone')?.getAttribute('aria-describedby')).toBe(
      'telefone-dica telefone-erro',
    );
    http.expectNone('/api/auth/login');
  });

  it('ignora o redirecionamento externo e abre a área do cliente', async () => {
    await harness.navigateByUrl('/cadastro?redirect=//evil.com');
    expect(elemento.querySelector('a[href^="/login"]')?.getAttribute('href')).toBe('/login');
    await enviar();
    criarCliente();
    const navegacao = navegacaoConcluida();
    http.expectOne('/api/auth/login').flush(CLIENTE_API);
    await navegacao;
    await renderizar(harness);

    expect(TestBed.inject(Router).url).toBe('/meus-agendamentos');
    http.expectOne('/api/appointments/me').flush([]);
    http.expectOne('/api/business-hours').flush(EXPEDIENTE_API);
  });

  it('mostra o detalhe do conflito enviado pela API', async () => {
    await enviar();
    http
      .expectOne('/api/customers')
      .flush(
        { title: 'Conflito', status: 409, detail: 'Este e-mail já está cadastrado.' },
        { status: 409, statusText: 'Conflict' },
      );
    await renderizar(harness);
    expect(elemento.querySelector('[aria-live]')?.textContent).toContain(
      'Este e-mail já está cadastrado.',
    );
    http.expectNone('/api/auth/login');
  });

  it('repete apenas o login se a conta já foi criada', async () => {
    await enviar();
    criarCliente();
    http
      .expectOne('/api/auth/login')
      .flush(null, { status: 503, statusText: 'Service Unavailable' });
    await renderizar(harness);
    expect(elemento.querySelector('[aria-live]')?.textContent).toContain('Sua conta foi criada.');

    clicar(elemento, 'button[type="submit"]');
    http.expectNone('/api/customers');
    http
      .expectOne('/api/auth/login')
      .flush(null, { status: 503, statusText: 'Service Unavailable' });
  });
});
