import { IntervaloHorario } from './intervalo-horario';

export interface HorarioFuncionamento {
  readonly fusoHorario: string;
  readonly diasDaJanela: number;
  readonly diasAbertos: readonly {
    readonly diaDaSemana: number;
    readonly expediente: IntervaloHorario;
  }[];
  readonly intervalos: readonly IntervaloHorario[];
}
