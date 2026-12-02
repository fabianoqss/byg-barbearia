import { HorarioFuncionamento } from '../../../shared/models/horario-funcionamento';
import { gerarDias } from './gerar-dias';

describe('gerarDias', () => {
  it('inclui hoje quando aberto e conta os dias fechados no limite da janela', () => {
    const expediente: HorarioFuncionamento = {
      fusoHorario: 'America/Recife',
      diasDaJanela: 4,
      diasAbertos: [5, 6, 1, 2].map((diaDaSemana) => ({
        diaDaSemana,
        expediente: { inicio: '08:00', fim: '18:00' },
      })),
      intervalos: [],
    };

    const dias = gerarDias('2026-12-04', expediente);
    expect(dias.map(({ data }) => data)).toEqual(['2026-12-04', '2026-12-05', '2026-12-07']);
    expect(dias[2].rotuloCompleto).toBe('segunda-feira, 7 de dezembro de 2026');
  });

  it('retorna uma lista vazia quando nenhum dia da janela está aberto', () => {
    expect(
      gerarDias('2026-12-06', {
        fusoHorario: 'America/Recife',
        diasDaJanela: 1,
        diasAbertos: [{ diaDaSemana: 1, expediente: { inicio: '08:00', fim: '18:00' } }],
        intervalos: [],
      }),
    ).toEqual([]);
  });
});
