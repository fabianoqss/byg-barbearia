import { HttpTestingController } from '@angular/common/http/testing';
import { RouterTestingHarness } from '@angular/router/testing';
import { vi } from 'vitest';
import { AGENDAMENTO_BARBEIRO_API, BARBEIRO_API, EXPEDIENTE_API } from '../../testing/api.fixtures';
import {
  autenticar,
  clicar,
  configurarComponenteHttp,
  renderizar,
} from '../../testing/componente-http';

describe('Painel', () => {
  let http: HttpTestingController;
  let harness: RouterTestingHarness;
  let elemento: HTMLElement;

  beforeEach(async () => {
    vi.useFakeTimers({ toFake: ['Date'] });
    vi.setSystemTime(new Date('2026-12-04T01:00:00Z'));
    http = configurarComponenteHttp();
    autenticar(http, BARBEIRO_API);
    harness = await RouterTestingHarness.create('/painel');
    elemento = harness.routeNativeElement!;
    http.expectOne('/api/business-hours').flush(EXPEDIENTE_API);
    await renderizar(harness);
  });

  afterEach(() => {
    http.verify();
    vi.useRealTimers();
  });

  it('usa o dia local e mostra horários, clientes e receita dos agendados', async () => {
    http.expectOne('/api/appointments/barber?date=2026-12-03').flush([
      {
        ...AGENDAMENTO_BARBEIRO_API,
        id: 22,
        customerName: 'Caio',
        startAt: '2026-12-04T01:30:00Z',
        endAt: '2026-12-04T02:00:00Z',
        status: 'CANCELLED',
        price: 40,
      },
      AGENDAMENTO_BARBEIRO_API,
    ]);
    await renderizar(harness);

    expect(elemento.querySelector<HTMLInputElement>('#dia-painel')?.value).toBe('2026-12-03');
    const primeiro = elemento.querySelector('main li:first-child')!;
    expect(primeiro.textContent).toContain('Ana Lima');
    expect(primeiro.querySelector('time')?.textContent).toBe('15:00');
    expect(primeiro.querySelector('a')?.getAttribute('href')).toBe('https://wa.me/5583912345678');
    expect(primeiro.querySelector('a')?.textContent?.trim()).toBe('(83) 91234-5678');
    expect(elemento.querySelectorAll('main li button')).toHaveLength(0);
    expect(Array.from(elemento.querySelectorAll('dd'), (dd) => dd.textContent)).toEqual([
      '1',
      'R$\u00a065,00',
    ]);
  });

  it('busca outro dia ao avançar ou mudar o campo de data', async () => {
    http.expectOne('/api/appointments/barber?date=2026-12-03').flush([]);
    await renderizar(harness);
    clicar(elemento, 'button[aria-label="Próximo dia"]');
    await renderizar(harness);
    http.expectOne('/api/appointments/barber?date=2026-12-04').flush([]);
    await renderizar(harness);
    const campo = elemento.querySelector<HTMLInputElement>('#dia-painel')!;
    campo.value = '2026-12-09';
    campo.dispatchEvent(new Event('change'));
    await renderizar(harness);
    http.expectOne('/api/appointments/barber?date=2026-12-09').flush([]);
    await renderizar(harness);
    clicar(elemento, 'button[aria-label="Dia anterior"]');
    await renderizar(harness);
    http.expectOne('/api/appointments/barber?date=2026-12-08').flush([]);
    await renderizar(harness);
    expect(elemento.querySelector('main')?.textContent).toContain(
      'Nenhum agendamento para este dia.',
    );
  });

  it('cancela um horário futuro e recalcula a receita', async () => {
    const agendamento = {
      ...AGENDAMENTO_BARBEIRO_API,
      startAt: '2026-12-04T01:15:00Z',
      endAt: '2026-12-04T01:45:00Z',
    };
    http.expectOne('/api/appointments/barber?date=2026-12-03').flush([agendamento]);
    await renderizar(harness);
    clicar(elemento, 'main li button');
    await renderizar(harness);
    clicar(elemento, 'main li button:nth-child(2)');
    http
      .expectOne({ method: 'PATCH', url: '/api/appointments/21/cancel' })
      .flush(null, { status: 204, statusText: 'No Content' });
    await renderizar(harness);
    http
      .expectOne('/api/appointments/barber?date=2026-12-03')
      .flush([{ ...agendamento, status: 'CANCELLED' }]);
    await renderizar(harness);

    expect(Array.from(elemento.querySelectorAll('dd'), (dd) => dd.textContent)).toEqual([
      '0',
      'R$\u00a00,00',
    ]);
  });

  it.each([
    { status: 204, detalhe: 'Agendamento cancelado.' },
    { status: 404, detalhe: 'Agendamento não encontrado.' },
  ])(
    'conclui o cancelamento com status $status mesmo após mudar o dia',
    async ({ status, detalhe }) => {
      http.expectOne('/api/appointments/barber?date=2026-12-03').flush([
        {
          ...AGENDAMENTO_BARBEIRO_API,
          startAt: '2026-12-04T01:15:00Z',
          endAt: '2026-12-04T01:45:00Z',
        },
      ]);
      await renderizar(harness);
      clicar(elemento, 'main li button');
      await renderizar(harness);
      clicar(elemento, 'main li button:nth-child(2)');
      const cancelamento = http.expectOne({ method: 'PATCH', url: '/api/appointments/21/cancel' });

      clicar(elemento, 'button[aria-label="Próximo dia"]');
      await renderizar(harness);
      http.expectOne('/api/appointments/barber?date=2026-12-04').flush([]);
      expect(cancelamento.cancelled).toBe(false);
      cancelamento.flush(status === 204 ? null : { status, detail: detalhe }, {
        status,
        statusText: detalhe,
      });
      await renderizar(harness);

      expect(elemento.querySelector('main')?.textContent).toContain(detalhe);
      http.expectNone('/api/appointments/barber?date=2026-12-04');
    },
  );

  it.each([
    { status: 404, detalhe: 'Agendamento não encontrado.' },
    { status: 409, detalhe: 'Este agendamento já começou.' },
  ])(
    'mostra o detalhe do status $status e atualiza a agenda e a receita',
    async ({ status, detalhe }) => {
      const agendamento = {
        ...AGENDAMENTO_BARBEIRO_API,
        startAt: '2026-12-04T01:15:00Z',
        endAt: '2026-12-04T01:45:00Z',
      };
      const url = '/api/appointments/barber?date=2026-12-03';
      http.expectOne(url).flush([agendamento]);
      await renderizar(harness);
      expect(elemento.querySelector('#titulo-total + dl')?.textContent).toContain('65,00');
      clicar(elemento, 'main li button');
      await renderizar(harness);
      clicar(elemento, 'main li button:nth-child(2)');

      http
        .expectOne({ method: 'PATCH', url: '/api/appointments/21/cancel' })
        .flush({ status, detail: detalhe }, { status, statusText: detalhe });
      await renderizar(harness);
      expect(elemento.querySelector('main > [role="status"]')?.textContent).toContain(detalhe);
      http.expectOne(url).flush(status === 404 ? [] : [{ ...agendamento, status: 'CANCELLED' }]);
      await renderizar(harness);

      expect(elemento.querySelector('main')?.textContent).not.toContain('Agendado');
      expect(elemento.querySelector('main li button')).toBeNull();
      expect(Array.from(elemento.querySelectorAll('dd'), (dd) => dd.textContent)).toEqual([
        '0',
        'R$\u00a00,00',
      ]);
    },
  );
});
