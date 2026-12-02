import { HorarioFuncionamento } from '../../../shared/models/horario-funcionamento';
import { dataCivil, somarDias } from '../../../shared/utils/datas';

const DIA_COMPLETO = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'full', timeZone: 'UTC' });
const DIAS = ['Dom', 'Seg', 'Ter', 'Qua', 'Qui', 'Sex', 'Sáb'];

export function gerarDias(hoje: string, expediente: HorarioFuncionamento) {
  const abertos = new Set(expediente.diasAbertos.map((dia) => dia.diaDaSemana));

  return Array.from({ length: expediente.diasDaJanela }, (_, deslocamento) => {
    const data = somarDias(hoje, deslocamento);
    const referencia = dataCivil(data);
    const diaDaSemana = referencia.getUTCDay();
    return {
      data,
      diaDaSemana,
      semana: DIAS[diaDaSemana],
      numero: `${data.slice(-2)}/${data.slice(5, 7)}`,
      rotuloCompleto: DIA_COMPLETO.format(referencia),
    };
  }).filter(({ diaDaSemana }) => abertos.has(diaDaSemana));
}
