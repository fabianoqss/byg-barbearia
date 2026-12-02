import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { firstValueFrom } from 'rxjs';
import { AGENDAMENTO_API, AGENDAMENTO_BARBEIRO_API } from '../../testing/api.fixtures';
import { AgendamentosApi } from './agendamentos-api.service';

describe('AgendamentosApi', () => {
  let api: AgendamentosApi;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(AgendamentosApi);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('consulta a disponibilidade com data, serviço e barbeiro e mantém o horário ISO original', async () => {
    const inicio = '2026-12-03T15:00:00-03:00';
    const resposta = firstValueFrom(
      api.listarHorarios({ barbeiroId: 1, servicoId: 3, data: '2026-12-03' }),
    );
    http
      .expectOne({ method: 'GET', url: '/api/barbers/1/availability?date=2026-12-03&offeringId=3' })
      .flush({
        date: '2026-12-03',
        barberId: 1,
        offeringId: 3,
        slots: [{ startAt: inicio, time: '15:00' }],
      });
    expect(await resposta).toEqual([{ inicio, hora: '15:00' }]);
  });

  it('envia o horário original na criação e mapeia o agendamento retornado', async () => {
    const inicio = '2026-12-03T15:00:00-03:00';
    const resposta = firstValueFrom(api.criar(1, 3, inicio));
    const req = http.expectOne({ method: 'POST', url: '/api/appointments' });
    expect(req.request.body).toEqual({ barberId: 1, offeringId: 3, startAt: inicio });
    req.flush(AGENDAMENTO_API, { status: 201, statusText: 'Created' });
    expect(await resposta).toEqual({
      id: 21,
      barbeiro: 'Rafael Moreira',
      servico: 'Cabelo + Barba',
      preco: 65,
      inicio: '2026-12-03T18:00:00Z',
      fim: '2026-12-03T19:00:00Z',
      situacao: 'AGENDADO',
    });
  });

  it('mapeia os agendamentos do cliente, incluindo o status cancelado', async () => {
    const resposta = firstValueFrom(api.listarDoCliente());
    http
      .expectOne({ method: 'GET', url: '/api/appointments/me' })
      .flush([{ ...AGENDAMENTO_API, status: 'CANCELLED' }]);
    expect(await resposta).toMatchObject([{ barbeiro: 'Rafael Moreira', situacao: 'CANCELADO' }]);
  });

  it('envia a data da agenda e mapeia os dados do cliente', async () => {
    const resposta = firstValueFrom(api.listarDoBarbeiro('2026-12-03'));
    http
      .expectOne({ method: 'GET', url: '/api/appointments/barber?date=2026-12-03' })
      .flush([AGENDAMENTO_BARBEIRO_API]);
    expect(await resposta).toMatchObject([
      { cliente: 'Ana Lima', telefone: '83912345678', situacao: 'AGENDADO' },
    ]);
  });

  it('cancela com PATCH de corpo vazio', async () => {
    const resposta = firstValueFrom(api.cancelar(21));
    const req = http.expectOne({ method: 'PATCH', url: '/api/appointments/21/cancel' });
    expect(req.request.body).toBeNull();
    req.flush(null, { status: 204, statusText: 'No Content' });
    await expect(resposta).resolves.toBeNull();
  });
});
