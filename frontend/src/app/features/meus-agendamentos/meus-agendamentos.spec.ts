import { HttpTestingController } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { vi } from 'vitest';
import { AGENDAMENTO_API, CLIENTE_API, EXPEDIENTE_API } from '../../testing/api.fixtures';
import {
  autenticar,
  clicar,
  configurarComponenteHttp,
  navegacaoConcluida,
  renderizar,
} from '../../testing/componente-http';

describe('MeusAgendamentos', () => {
  let http: HttpTestingController;
  let harness: RouterTestingHarness;
  let elemento: HTMLElement;

  beforeEach(async () => {
    vi.useFakeTimers({ toFake: ['Date'] });
    vi.setSystemTime(new Date('2026-12-03T12:00:00Z'));
    http = configurarComponenteHttp();
    autenticar(http, CLIENTE_API);
    harness = await RouterTestingHarness.create('/meus-agendamentos');
    elemento = harness.routeNativeElement!;
    http.expectOne('/api/business-hours').flush(EXPEDIENTE_API);
  });

  afterEach(() => {
    http.verify();
    vi.useRealTimers();
  });

  it('separa agendados futuros de cancelados e agendados que já começaram', async () => {
    http.expectOne('/api/appointments/me').flush([
      { ...AGENDAMENTO_API, id: 22, offeringName: 'Barba cancelada', status: 'CANCELLED' },
      AGENDAMENTO_API,
      {
        ...AGENDAMENTO_API,
        id: 20,
        offeringName: 'Corte anterior',
        startAt: '2026-12-03T12:00:00Z',
      },
    ]);
    await renderizar(harness);

    const proximos = elemento.querySelector('section:first-of-type')!;
    expect(proximos.textContent).toContain('Cabelo + Barba');
    expect(proximos.textContent).toContain('Rafael Moreira');
    expect(proximos.querySelector('time')?.textContent).toContain('15:00');
    expect(proximos.querySelectorAll('li')).toHaveLength(1);
    const historico = elemento.querySelector('section:last-of-type')!;
    expect(historico.textContent).toContain('Barba cancelada');
    expect(historico.textContent).toContain('Corte anterior');
    expect(historico.querySelector('button')).toBeNull();
  });

  it('pede confirmação, cancela e atualiza a lista do cliente', async () => {
    http.expectOne('/api/appointments/me').flush([AGENDAMENTO_API]);
    await renderizar(harness);
    clicar(elemento, 'main li button');
    await renderizar(harness);
    http.expectNone('/api/appointments/21/cancel');
    clicar(elemento, 'main li button:nth-child(2)');
    http
      .expectOne({ method: 'PATCH', url: '/api/appointments/21/cancel' })
      .flush(null, { status: 204, statusText: 'No Content' });
    await renderizar(harness);
    http.expectOne('/api/appointments/me').flush([{ ...AGENDAMENTO_API, status: 'CANCELLED' }]);
    await renderizar(harness);

    expect(elemento.querySelector('section:first-of-type')?.textContent).toContain(
      'Você não tem próximos agendamentos.',
    );
    expect(elemento.querySelector('section:last-of-type')?.textContent).toContain('Cancelado');
  });

  it('encaminha para login preservando a rota se a sessão expirar', async () => {
    const navegacao = navegacaoConcluida();
    http.expectOne('/api/appointments/me').flush(null, { status: 401, statusText: 'Unauthorized' });
    await navegacao;

    expect(TestBed.inject(Router).url).toBe('/login?redirect=%2Fmeus-agendamentos');
  });

  it.each([
    { status: 404, detalhe: 'Agendamento não encontrado.', lista: [] },
    {
      status: 409,
      detalhe: 'Este agendamento já começou.',
      lista: [{ ...AGENDAMENTO_API, status: 'CANCELLED' }],
    },
  ])(
    'mostra o detalhe do cancelamento com status $status e atualiza a lista',
    async ({ status, detalhe, lista }) => {
      http.expectOne('/api/appointments/me').flush([AGENDAMENTO_API]);
      await renderizar(harness);
      clicar(elemento, 'main li button');
      await renderizar(harness);
      clicar(elemento, 'main li button:nth-child(2)');

      http
        .expectOne({ method: 'PATCH', url: '/api/appointments/21/cancel' })
        .flush({ status, detail: detalhe }, { status, statusText: detalhe });
      await renderizar(harness);
      expect(elemento.querySelector('main > [role="status"]')?.textContent).toContain(detalhe);
      http.expectOne('/api/appointments/me').flush(lista);
      await renderizar(harness);

      expect(elemento.querySelector('main')?.textContent).not.toContain('Agendado');
      expect(elemento.querySelector('main li button')).toBeNull();
      if (lista.length) {
        expect(elemento.querySelector('section:last-of-type')?.textContent).toContain('Cancelado');
      }
    },
  );
});
