import { HorarioFuncionamento } from '../../../shared/models/horario-funcionamento';
import { IntervaloHorario } from '../../../shared/models/intervalo-horario';

const DIAS = ['segunda', 'terça', 'quarta', 'quinta', 'sexta', 'sábado', 'domingo'];

export function faixa({ inicio, fim }: IntervaloHorario): string {
  return `${inicio.slice(0, 5)}–${fim.slice(0, 5)}`;
}

export function formatarExpediente(expediente: HorarioFuncionamento) {
  const horarios = new Map(
    expediente.diasAbertos.map(({ diaDaSemana, expediente }) => [diaDaSemana, faixa(expediente)]),
  );
  const grupos: { primeiro: number; ultimo: number; texto: string }[] = [];

  for (const [indice] of DIAS.entries()) {
    const texto = horarios.get((indice + 1) % 7) ?? 'Fechado';
    const anterior = grupos.at(-1);
    if (anterior?.texto === texto) {
      anterior.ultimo = indice;
    } else {
      grupos.push({ primeiro: indice, ultimo: indice, texto });
    }
  }

  return grupos.map(({ primeiro, ultimo, texto }) => {
    const inicial = DIAS[primeiro];
    const ultimoDia = DIAS[ultimo];
    const rotulo =
      primeiro === ultimo
        ? inicial
        : `${inicial} ${ultimo - primeiro === 1 ? 'e' : 'a'} ${ultimoDia}`;
    return { rotulo: rotulo[0].toLocaleUpperCase('pt-BR') + rotulo.slice(1), texto };
  });
}
