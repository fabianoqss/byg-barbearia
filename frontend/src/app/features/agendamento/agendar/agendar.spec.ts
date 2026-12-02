import { HttpTestingController } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { vi } from 'vitest';
import { SelecaoPendenteService } from '../../../core/agendamento/selecao-pendente.service';
import {
  AGENDAMENTO_API,
  BARBEIRO_API,
  BARBEIROS_API,
  CLIENTE_API,
  EXPEDIENTE_API,
  SERVICOS_API,
} from '../../../testing/api.fixtures';
import {
  autenticar,
  clicar,
  configurarComponenteHttp,
  navegacaoConcluida,
  preencherCampo,
  renderizar,
} from '../../../testing/componente-http';

const HORARIO = { startAt: '2026-12-03T15:00:00-03:00', time: '15:00' };
const CHAVE_PENDENTE = 'byg.agendamento.pendente';
const SELECAO = { barbeiroId: 1, servicoId: 3, data: '2026-12-03', inicio: HORARIO.startAt };

describe('Agendar', () => {
  let http: HttpTestingController;
  let harness: RouterTestingHarness;
  let elemento: HTMLElement;

  beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'] });
    vi.setSystemTime(new Date('2026-12-03T02:00:00Z'));
    sessionStorage.removeItem(CHAVE_PENDENTE);
    http = configurarComponenteHttp();
  });

  afterEach(() => {
    http.verify();
    sessionStorage.removeItem(CHAVE_PENDENTE);
    vi.useRealTimers();
  });

  async function abrir(url = '/agendar?servico=3'): Promise<void> {
    harness = await RouterTestingHarness.create(url);
    elemento = harness.routeNativeElement!;
    await carregarCatalogo();
  }

  async function carregarCatalogo(): Promise<void> {
    http.expectOne('/api/offerings').flush(SERVICOS_API);
    http.expectOne('/api/barbers').flush(BARBEIROS_API);
    http.expectOne('/api/business-hours').flush(EXPEDIENTE_API);
    await renderizar(harness);
  }

  async function escolherBarbeiroEDia(): Promise<void> {
    clicar(elemento, '#barbeiro button:first-child');
    await renderizar(harness);
    clicar(elemento, '#dia button:nth-child(2)');
    await renderizar(harness);
  }

  function devolverHorarios(
    data = '2026-12-03',
    servicoId = 3,
    barbeiroId = 1,
    slots = [HORARIO],
  ): void {
    http
      .expectOne(`/api/barbers/${barbeiroId}/availability?date=${data}&offeringId=${servicoId}`)
      .flush({ date: data, barberId: barbeiroId, offeringId: servicoId, slots });
  }

  it('pré-seleciona o serviço da URL e só oferece dias abertos na janela local', async () => {
    await abrir();
    expect(elemento.querySelector('#servico button[aria-pressed="true"]')?.textContent).toContain(
      'Cabelo + Barba',
    );
    clicar(elemento, '#barbeiro button:first-child');
    await renderizar(harness);

    expect(
      Array.from(elemento.querySelectorAll('#dia button'), (botao) =>
        botao.getAttribute('aria-label'),
      ),
    ).toEqual([
      'quarta-feira, 2 de dezembro de 2026',
      'quinta-feira, 3 de dezembro de 2026',
      'sexta-feira, 4 de dezembro de 2026',
      'sábado, 5 de dezembro de 2026',
    ]);
    http.expectNone((req) => req.url.endsWith('/availability'));
  });

  it('reconsulta ao mudar serviço, barbeiro ou dia e apresenta lista vazia', async () => {
    await abrir();
    await escolherBarbeiroEDia();
    expect(elemento.querySelector('#horario')?.textContent).toContain('Buscando horários');
    devolverHorarios();
    await renderizar(harness);
    clicar(elemento, '#horario button');
    await renderizar(harness);

    clicar(elemento, '#servico button:nth-child(2)');
    await renderizar(harness);
    devolverHorarios('2026-12-03', 9);
    await renderizar(harness);
    expect(elemento.querySelector('#horario button[aria-pressed="true"]')?.textContent).toContain(
      '15:00',
    );

    clicar(elemento, '#barbeiro button:nth-child(2)');
    await renderizar(harness);
    devolverHorarios('2026-12-03', 9, 2);
    await renderizar(harness);

    clicar(elemento, '#dia button:nth-child(3)');
    await renderizar(harness);
    devolverHorarios('2026-12-04', 9, 2, []);
    await renderizar(harness);
    expect(elemento.querySelector('#horario')?.textContent).toContain(
      'Não há horários disponíveis',
    );
  });

  it('preserva a seleção sem dados pessoais, faz login e revalida o horário restaurado', async () => {
    await abrir();
    await escolherBarbeiroEDia();
    devolverHorarios();
    await renderizar(harness);
    clicar(elemento, '#horario button');
    await renderizar(harness);
    clicar(elemento, '#confirmar-agendamento');
    await harness.fixture.whenStable();

    expect(TestBed.inject(Router).url).toBe('/login?redirect=%2Fagendar');
    expect(JSON.parse(sessionStorage.getItem('byg.agendamento.pendente')!)).toEqual({
      barbeiroId: 1,
      servicoId: 3,
      data: '2026-12-03',
      inicio: HORARIO.startAt,
    });
    http.expectNone('/api/appointments');
    elemento = harness.routeNativeElement!;
    expect(elemento.querySelector('a[href^="/cadastro"]')?.getAttribute('href')).toBe(
      '/cadastro?redirect=%2Fagendar',
    );
    preencherCampo(elemento, 'login', 'ana@example.com');
    preencherCampo(elemento, 'senha', 'segredo123');
    clicar(elemento, 'button[type="submit"]');
    const navegacao = navegacaoConcluida();
    http.expectOne('/api/auth/login').flush(CLIENTE_API);
    await navegacao;
    await renderizar(harness);
    expect(TestBed.inject(Router).url).toBe('/agendar');

    elemento = harness.routeNativeElement!;
    await carregarCatalogo();
    devolverHorarios();
    await renderizar(harness);
    expect(elemento.querySelector('#horario button[aria-pressed="true"]')?.textContent).toContain(
      '15:00',
    );
    expect(sessionStorage.getItem('byg.agendamento.pendente')).toBeNull();
  });

  it('guarda a seleção ao clicar em Criar conta', async () => {
    await abrir();
    await escolherBarbeiroEDia();
    devolverHorarios();
    await renderizar(harness);
    clicar(elemento, '#horario button');
    await renderizar(harness);

    const navegacao = navegacaoConcluida();
    clicar(elemento, 'aside a[href^="/cadastro"]');
    await navegacao;

    expect(TestBed.inject(Router).url).toBe('/cadastro?redirect=%2Fagendar');
    expect(JSON.parse(sessionStorage.getItem(CHAVE_PENDENTE)!)).toEqual(SELECAO);
    http.expectNone('/api/appointments');
  });

  it('mostra a falha da disponibilidade e permite tentar novamente', async () => {
    await abrir();
    await escolherBarbeiroEDia();
    const detalhe = 'Não foi possível consultar a disponibilidade agora.';
    http
      .expectOne('/api/barbers/1/availability?date=2026-12-03&offeringId=3')
      .flush({ detail: detalhe }, { status: 503, statusText: 'Indisponível' });
    await renderizar(harness);
    expect(elemento.querySelector('#horario [role="status"]')?.textContent).toContain(detalhe);

    clicar(elemento, '#horario byg-estado-consulta button');
    await renderizar(harness);
    devolverHorarios();
    await renderizar(harness);

    expect(elemento.querySelector('#horario button')?.textContent).toContain('15:00');
    expect(elemento.querySelector('#horario')?.textContent).not.toContain(detalhe);
  });

  it('restaura os dados do armazenamento e deixa vazio um horário que saiu da disponibilidade', async () => {
    sessionStorage.setItem(
      'byg.agendamento.pendente',
      JSON.stringify({
        barbeiroId: 1,
        servicoId: 3,
        data: '2026-12-03',
        inicio: HORARIO.startAt,
      }),
    );
    autenticar(http, CLIENTE_API);
    await abrir('/agendar');
    devolverHorarios('2026-12-03', 3, 1, [{ startAt: '2026-12-03T15:30:00-03:00', time: '15:30' }]);
    await renderizar(harness);

    expect(elemento.querySelector('#barbeiro button[aria-pressed="true"]')?.textContent).toContain(
      'Rafael Moreira',
    );
    expect(elemento.querySelector('#horario button')?.textContent).toContain('15:30');
    expect(elemento.querySelector('#horario button[aria-pressed="true"]')).toBeNull();
    expect(elemento.querySelector<HTMLButtonElement>('#confirmar-agendamento')?.disabled).toBe(
      true,
    );
  });

  it.each([
    { usuario: BARBEIRO_API, url: '/agendar' },
    { usuario: CLIENTE_API, url: '/agendar?servico=9' },
    { usuario: null, url: '/agendar?servico=' },
  ])('limpa a seleção pendente ao abrir $url com sessão $usuario', async ({ usuario, url }) => {
    if (usuario) {
      autenticar(http, usuario);
    }
    const pendente = TestBed.inject(SelecaoPendenteService);
    pendente.salvar(SELECAO);
    await abrir(url);

    expect(sessionStorage.getItem(CHAVE_PENDENTE)).toBeNull();
    expect(pendente.consumir()).toBeNull();
    expect(elemento.querySelector('#barbeiro button[aria-pressed="true"]')).toBeNull();
    http.expectNone((req) => req.url.endsWith('/availability'));
  });

  it('envia o startAt original e apresenta o resumo obtido no 201', async () => {
    autenticar(http, CLIENTE_API);
    await abrir();
    await escolherBarbeiroEDia();
    devolverHorarios();
    await renderizar(harness);
    clicar(elemento, '#horario button');
    await renderizar(harness);
    clicar(elemento, '#confirmar-agendamento');

    const req = http.expectOne({ method: 'POST', url: '/api/appointments' });
    expect(req.request.body).toEqual({ barberId: 1, offeringId: 3, startAt: HORARIO.startAt });
    req.flush(AGENDAMENTO_API, { status: 201, statusText: 'Created' });
    await renderizar(harness);

    expect(elemento.querySelector('h1')?.textContent).toContain('Agendamento confirmado');
    expect(elemento.querySelector('main time')?.textContent).toContain('15:00');
    expect(elemento.querySelector('main a')?.getAttribute('href')).toBe('/meus-agendamentos');
  });

  it.each([409, 422])('mostra o detalhe no status %s e recarrega horários', async (status) => {
    autenticar(http, CLIENTE_API);
    await abrir();
    await escolherBarbeiroEDia();
    devolverHorarios();
    await renderizar(harness);
    clicar(elemento, '#horario button');
    await renderizar(harness);
    clicar(elemento, '#confirmar-agendamento');

    http
      .expectOne('/api/appointments')
      .flush(
        { title: 'Agendamento recusado', status, detail: 'Este horário não está mais disponível.' },
        { status, statusText: 'Agendamento recusado' },
      );
    await renderizar(harness);
    devolverHorarios('2026-12-03', 3, 1, []);
    await renderizar(harness);
    expect(elemento.querySelector('aside')?.textContent).toContain(
      'Este horário não está mais disponível.',
    );
    expect(elemento.querySelector<HTMLButtonElement>('#confirmar-agendamento')?.disabled).toBe(
      true,
    );
  });

  it.each([
    { status: 403, detalhe: 'Você não tem permissão para agendar.' },
    { status: 404, detalhe: 'Serviço não encontrado.' },
  ])(
    'mostra o detalhe no status $status sem confirmar o agendamento',
    async ({ status, detalhe }) => {
      autenticar(http, CLIENTE_API);
      await abrir();
      await escolherBarbeiroEDia();
      devolverHorarios();
      await renderizar(harness);
      clicar(elemento, '#horario button');
      await renderizar(harness);
      clicar(elemento, '#confirmar-agendamento');

      http
        .expectOne({ method: 'POST', url: '/api/appointments' })
        .flush({ status, detail: detalhe }, { status, statusText: detalhe });
      await renderizar(harness);

      expect(elemento.querySelector('aside [aria-live]')?.textContent).toContain(detalhe);
      expect(elemento.querySelector('h1')?.textContent).not.toContain('Agendamento confirmado');
      expect(elemento.querySelector<HTMLButtonElement>('#confirmar-agendamento')?.disabled).toBe(
        false,
      );
      expect(TestBed.inject(Router).url).toBe('/agendar?servico=3');
    },
  );

  it('retira da lista o horário que começou na próxima atualização de 30 segundos', async () => {
    vi.useRealTimers();
    vi.useFakeTimers({ toFake: ['Date', 'setInterval', 'clearInterval'] });
    vi.setSystemTime(new Date('2026-12-03T02:00:00Z'));
    await abrir();
    await escolherBarbeiroEDia();
    devolverHorarios();
    await renderizar(harness);
    clicar(elemento, '#horario button');
    await renderizar(harness);

    vi.setSystemTime(new Date('2026-12-03T18:00:00Z'));
    await vi.advanceTimersByTimeAsync(29_999);
    await renderizar(harness);
    expect(elemento.querySelector('#horario button')).not.toBeNull();

    await vi.advanceTimersByTimeAsync(1);
    await renderizar(harness);
    expect(elemento.querySelector('#horario button')).toBeNull();
    expect(elemento.querySelector<HTMLButtonElement>('#confirmar-agendamento')?.disabled).toBe(
      true,
    );
  });

  it('preserva a seleção e volta ao login se a sessão expirar ao confirmar', async () => {
    autenticar(http, CLIENTE_API);
    await abrir();
    await escolherBarbeiroEDia();
    devolverHorarios();
    await renderizar(harness);
    clicar(elemento, '#horario button');
    await renderizar(harness);
    clicar(elemento, '#confirmar-agendamento');

    const navegacao = navegacaoConcluida();
    http.expectOne('/api/appointments').flush(null, { status: 401, statusText: 'Unauthorized' });
    await navegacao;
    expect(TestBed.inject(Router).url).toBe('/login?redirect=%2Fagendar');
    expect(JSON.parse(sessionStorage.getItem('byg.agendamento.pendente')!)).toMatchObject({
      barbeiroId: 1,
      servicoId: 3,
      inicio: HORARIO.startAt,
    });
  });

  it('explica que uma sessão de barbeiro não pode reservar', async () => {
    autenticar(http, BARBEIRO_API);
    await abrir();
    expect(elemento.querySelector('aside')?.textContent).toContain(
      'Somente clientes podem agendar online.',
    );
    expect(elemento.querySelector('#confirmar-agendamento')).toBeNull();
  });
});
