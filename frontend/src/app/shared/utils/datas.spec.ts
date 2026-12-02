import { DataNoFuso } from '../pipes/data-no-fuso';
import { dataCivilValida, dataNoFuso, somarDias } from './datas';

describe('datas no fuso da barbearia', () => {
  it('usa o fuso fornecido pela API para descobrir o dia civil', () => {
    const instante = new Date('2027-01-01T02:59:59Z');
    expect(dataNoFuso(instante, 'America/Recife')).toBe('2026-12-31');
    expect(dataNoFuso(instante, 'UTC')).toBe('2027-01-01');
    expect(dataNoFuso(new Date('2027-01-01T03:00:00Z'), 'America/Recife')).toBe('2027-01-01');
  });

  it('exibe os instantes UTC na data e no horário local da loja', () => {
    const pipe = new DataNoFuso();
    expect(pipe.transform('2026-12-04T01:30:00Z', 'America/Recife', 'data')).toBe(
      '3 de dezembro de 2026',
    );
    expect(pipe.transform('2026-12-04T01:30:00Z', 'America/Recife', 'hora')).toBe('22:30');
  });

  it('avança e volta dias civis entre meses e anos', () => {
    expect(somarDias('2026-12-31', 1)).toBe('2027-01-01');
    expect(somarDias('2028-03-01', -1)).toBe('2028-02-29');
  });

  it.each(['2026-02-29', '2026-13-01', '03/12/2026', '', '2026-12-03T15:00:00Z'])(
    'rejeita a data civil inválida %s',
    (data) => expect(dataCivilValida(data)).toBe(false),
  );
});
