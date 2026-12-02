import { Location } from '@angular/common';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { vi } from 'vitest';
import { App } from '../../app';
import { routes } from '../../app.routes';
import { CLIENTE_API, BARBEIRO_API, EXPEDIENTE_API } from '../../testing/api.fixtures';
import {
  autenticar,
  clicar,
  navegacaoConcluida,
  preencherCampo,
} from '../../testing/componente-http';
import { authInterceptor } from '../auth/auth.interceptor';
import { AuthService } from '../auth/auth.service';

const CHAVE = 'byg.telegram.pendente';
const TOKEN = 'A-_'.padEnd(43, 'z');
const API = '/api/notification-channels/telegram';
const DICA = 'Entre ou crie sua conta para receber a confirmação no Telegram.';
const SUCESSO = 'Telegram conectado! Você vai receber a confirmação e o lembrete por lá.';

describe('Vinculação do Telegram', () => {
  let http: HttpTestingController;
  let router: Router;
  let fixture: ComponentFixture<App>;
  let elemento: HTMLElement;

  beforeEach(() => {
    sessionStorage.removeItem(CHAVE);
    TestBed.configureTestingModule({
      providers: [
        provideRouter(routes),
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
  });

  afterEach(() => {
    http.verify();
    sessionStorage.removeItem(CHAVE);
    document.cookie = 'XSRF-TOKEN=; Max-Age=0; path=/';
  });

  function iniciar(): void {
    fixture = TestBed.createComponent(App);
    elemento = fixture.nativeElement;
    fixture.detectChanges();
  }

  async function navegar(url: string): Promise<void> {
    await router.navigateByUrl(url);
    fixture.detectChanges();
  }

  function devolverCatalogo(): void {
    http.expectOne('/api/offerings').flush([]);
    http.expectOne('/api/barbers').flush([]);
    http.expectOne('/api/business-hours').flush(EXPEDIENTE_API);
    fixture.detectChanges();
  }

  function pedidoDeVinculo() {
    const pedido = http.expectOne({ method: 'POST', url: API });
    expect(pedido.request.body).toEqual({ token: TOKEN });
    return pedido;
  }

  it('captura o token em Agendar e substitui a URL preservando os demais parâmetros e o fragmento', async () => {
    iniciar();
    const substituir = vi.spyOn(TestBed.inject(Location), 'replaceState');
    await navegar(`/agendar?servico=3&vincular=${TOKEN}&filtro=a&filtro=b#horario`);
    devolverCatalogo();

    expect(router.url).toBe('/agendar?servico=3&filtro=a&filtro=b#horario');
    expect(substituir).toHaveBeenCalledWith(router.url, '', expect.any(Object));
    expect(sessionStorage.getItem(CHAVE)).toBe(TOKEN);
    expect(elemento.querySelector('main')?.textContent).toContain(DICA);
    http.expectNone(API);
  });

  it.each([
    '',
    'a'.repeat(42),
    'a'.repeat(44),
    '!'.repeat(43),
    `${TOKEN}%0A`,
    `${TOKEN}&vincular=${TOKEN}`,
  ])('remove um parâmetro inválido sem guardar o token (%s)', async (valor) => {
    iniciar();
    await navegar(`/agendar?vincular=${valor}`);
    devolverCatalogo();

    expect(router.url).toBe('/agendar');
    expect(sessionStorage.getItem(CHAVE)).toBeNull();
    expect(elemento.querySelector('main')?.textContent).not.toContain(DICA);
    http.expectNone(API);
  });

  it('captura o token em uma URL desconhecida e mantém os outros parâmetros na página inicial', async () => {
    iniciar();
    await navegar(`/rota-desconhecida?vincular=${TOKEN}&filtro=novos#topo`);
    devolverCatalogo();

    expect(router.url).toBe('/?filtro=novos#topo');
    expect(sessionStorage.getItem(CHAVE)).toBe(TOKEN);
    http.expectNone(API);
  });

  it('captura o token antes de redirecionar uma rota protegida ao login e vincula após entrar', async () => {
    iniciar();
    await navegar(`/meus-agendamentos?filtro=abertos&vincular=${TOKEN}#lista`);
    expect(router.parseUrl(router.url).queryParams).toEqual({
      redirect: '/meus-agendamentos?filtro=abertos#lista',
    });
    expect(sessionStorage.getItem(CHAVE)).toBe(TOKEN);
    http.expectNone(API);

    preencherCampo(elemento, 'login', 'ana@example.com');
    preencherCampo(elemento, 'senha', 'segredo123');
    clicar(elemento, 'button[type="submit"]');
    const navegacao = navegacaoConcluida();
    http.expectOne('/api/auth/login').flush(CLIENTE_API);
    await navegacao;
    fixture.detectChanges();

    pedidoDeVinculo().flush(null, { status: 204, statusText: 'No Content' });
    http.expectOne('/api/appointments/me').flush([]);
    http.expectOne('/api/business-hours').flush(EXPEDIENTE_API);
    fixture.detectChanges();

    expect(router.url).toBe('/meus-agendamentos?filtro=abertos#lista');
    expect(sessionStorage.getItem(CHAVE)).toBeNull();
    expect(elemento.querySelector('byg-aviso-telegram [role="status"]')?.textContent).toContain(
      SUCESSO,
    );
  });

  it('vincula após o login automático do cadastro e mantém o destino de agendamento', async () => {
    iniciar();
    await navegar(`/cadastro?vincular=${TOKEN}&redirect=%2Fagendar`);
    expect(router.url).toBe('/cadastro?redirect=%2Fagendar');

    for (const [campo, valor] of Object.entries({
      nome: 'Ana Lima',
      email: 'ana@example.com',
      telefone: '83912345678',
      senha: 'segredo123',
      confirmacao: 'segredo123',
    })) {
      preencherCampo(elemento, campo, valor);
    }
    clicar(elemento, 'button[type="submit"]');
    http.expectOne('/api/customers').flush(null, { status: 201, statusText: 'Created' });
    http.expectNone(API);
    const navegacao = navegacaoConcluida();
    http.expectOne('/api/auth/login').flush(CLIENTE_API);
    await navegacao;
    fixture.detectChanges();

    expect(router.url).toBe('/agendar');
    pedidoDeVinculo().flush(null, { status: 204, statusText: 'No Content' });
    devolverCatalogo();
    expect(elemento.querySelector('main')?.textContent).not.toContain(DICA);
    expect(sessionStorage.getItem(CHAVE)).toBeNull();
  });

  it('vincula para um barbeiro já autenticado, com CSRF e aviso dispensável', async () => {
    document.cookie = 'XSRF-TOKEN=token-csrf; path=/';
    autenticar(http, BARBEIRO_API);
    iniciar();
    await navegar(`/agendar?vincular=${TOKEN}`);

    const pedido = pedidoDeVinculo();
    expect(pedido.request.headers.get('X-XSRF-TOKEN')).toBe('token-csrf');
    pedido.flush(null, { status: 204, statusText: 'No Content' });
    devolverCatalogo();

    const aviso = elemento.querySelector('byg-aviso-telegram [role="status"]');
    expect(aviso?.getAttribute('aria-live')).toBe('polite');
    expect(aviso?.textContent).toContain(SUCESSO);
    expect(elemento.querySelector('main')?.textContent).not.toContain(DICA);
    clicar(elemento, 'byg-aviso-telegram button');
    fixture.detectChanges();
    expect(aviso?.textContent).not.toContain(SUCESSO);
    expect(sessionStorage.getItem(CHAVE)).toBeNull();
    await navegar('/login');
    http.expectNone(API);
  });

  it.each([
    { status: 400, mensagem: 'Link do Telegram inválido.' },
    { status: 422, mensagem: 'Este link do Telegram expirou.' },
    { status: 401, mensagem: '' },
  ])('descarta o token em caso de $status', async ({ status, mensagem }) => {
    autenticar(http, CLIENTE_API);
    iniciar();
    await navegar(`/login?vincular=${TOKEN}`);
    pedidoDeVinculo().flush(
      { detail: 'Este link do Telegram expirou.' },
      { status, statusText: 'Falha' },
    );
    fixture.detectChanges();

    expect(sessionStorage.getItem(CHAVE)).toBeNull();
    expect(elemento.querySelector('byg-aviso-telegram [role="status"]')?.textContent?.trim()).toBe(
      mensagem,
    );
    await navegar('/cadastro');
    http.expectNone(API);
  });

  it.each([503, 0])(
    'mantém o token após falha %s e tenta de novo em outra navegação',
    async (status) => {
      sessionStorage.setItem(CHAVE, TOKEN);
      autenticar(http, CLIENTE_API);
      iniciar();
      await navegar('/login');

      const pedido = pedidoDeVinculo();
      if (status === 0) {
        pedido.error(new ProgressEvent('error'));
      } else {
        pedido.flush(null, { status, statusText: 'Indisponível' });
      }
      fixture.detectChanges();
      expect(sessionStorage.getItem(CHAVE)).toBe(TOKEN);
      http.expectNone(API);

      await navegar('/cadastro');
      pedidoDeVinculo().flush(null, { status: 204, statusText: 'No Content' });
      expect(sessionStorage.getItem(CHAVE)).toBeNull();
    },
  );

  it('limpa o token pendente ao sair, mesmo com uma requisição em andamento', async () => {
    autenticar(http, CLIENTE_API);
    iniciar();
    await navegar(`/login?vincular=${TOKEN}`);
    const pedido = pedidoDeVinculo();

    TestBed.inject(AuthService).logout().subscribe();
    http.expectOne('/api/auth/logout').flush(null, { status: 204, statusText: 'No Content' });
    expect(sessionStorage.getItem(CHAVE)).toBeNull();
    pedido.flush(null, { status: 204, statusText: 'No Content' });
    fixture.detectChanges();

    expect(elemento.querySelector('byg-aviso-telegram')?.textContent).not.toContain(SUCESSO);
    await navegar('/cadastro');
    http.expectNone(API);
  });
});
