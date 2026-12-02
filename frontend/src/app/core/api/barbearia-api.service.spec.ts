import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { firstValueFrom } from 'rxjs';
import { BARBEIROS_API, EXPEDIENTE_API, SERVICOS_API } from '../../testing/api.fixtures';
import { BarbeariaApi } from './barbearia-api.service';

describe('BarbeariaApi', () => {
  let api: BarbeariaApi;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(BarbeariaApi);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('mapeia ofertas ativas com ID numérico e preço da API', async () => {
    const resposta = firstValueFrom(api.listarServicos());
    http.expectOne({ method: 'GET', url: '/api/offerings' }).flush(SERVICOS_API);
    expect(await resposta).toContainEqual({
      id: 9,
      nome: 'Corte',
      duracaoMinutos: 30,
      preco: 40.5,
    });
  });

  it('deriva as iniciais do primeiro e do último nome', async () => {
    const resposta = firstValueFrom(api.listarBarbeiros());
    http
      .expectOne({ method: 'GET', url: '/api/barbers' })
      .flush([...BARBEIROS_API, { id: 7, name: 'Éder' }]);
    expect(await resposta).toEqual([
      { id: 1, nome: 'Rafael Moreira', iniciais: 'RM' },
      { id: 2, nome: 'Gabriel Alves Martins', iniciais: 'GM' },
      { id: 7, nome: 'Éder', iniciais: 'É' },
    ]);
  });

  it('mapeia o fuso, a janela, dias abertos e intervalos do expediente', async () => {
    const resposta = firstValueFrom(api.obterExpediente());
    http.expectOne({ method: 'GET', url: '/api/business-hours' }).flush(EXPEDIENTE_API);
    expect(await resposta).toMatchObject({
      fusoHorario: 'America/Recife',
      diasDaJanela: 5,
      diasAbertos: Array.from({ length: 5 }, (_, i) => ({
        diaDaSemana: i + 1,
        expediente: { inicio: '08:00', fim: '18:00' },
      })).concat([{ diaDaSemana: 6, expediente: { inicio: '09:00', fim: '15:00' } }]),
      intervalos: [{ inicio: '12:00', fim: '13:00' }],
    });
  });
});
