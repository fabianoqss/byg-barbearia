import { TestBed } from '@angular/core/testing';
import { SelecaoPendenteService } from './selecao-pendente.service';

const CHAVE = 'byg.agendamento.pendente';
const SELECAO = {
  barbeiroId: 1,
  servicoId: 3,
  data: '2026-12-03',
  inicio: '2026-12-03T15:00:00-03:00',
};

describe('SelecaoPendenteService', () => {
  let servico: SelecaoPendenteService;

  beforeEach(() => {
    servico = TestBed.inject(SelecaoPendenteService);
  });

  afterEach(() => sessionStorage.removeItem(CHAVE));

  it.each([
    '{',
    'null',
    '[]',
    '42',
    '{}',
    JSON.stringify({ ...SELECAO, barbeiroId: '1' }),
    JSON.stringify({ ...SELECAO, servicoId: 0 }),
    JSON.stringify({ ...SELECAO, servicoId: 1.5 }),
    JSON.stringify({ ...SELECAO, servicoId: Number.MAX_SAFE_INTEGER + 1 }),
    JSON.stringify({ ...SELECAO, data: '2026-02-31' }),
    JSON.stringify({ ...SELECAO, inicio: '2026-12-03' }),
    JSON.stringify({ ...SELECAO, inicio: '2026-12-03T15:00:00' }),
    JSON.stringify({ ...SELECAO, inicio: '2026-02-31T15:00:00-03:00' }),
  ])('descarta e remove a seleção armazenada inválida %s', (valor) => {
    sessionStorage.setItem(CHAVE, valor);

    expect(servico.consumir()).toBeNull();
    expect(sessionStorage.getItem(CHAVE)).toBeNull();
  });

  it.each([SELECAO.inicio, '2026-12-03T18:00:00.123456Z'])(
    'consome apenas os campos esperados e preserva o horário original %s',
    (inicio) => {
      const selecao = { ...SELECAO, inicio };
      sessionStorage.setItem(CHAVE, JSON.stringify({ ...selecao, extra: 'descartar' }));

      expect(servico.consumir()).toEqual(selecao);
      expect(servico.consumir()).toBeNull();
      expect(sessionStorage.getItem(CHAVE)).toBeNull();
    },
  );
});
