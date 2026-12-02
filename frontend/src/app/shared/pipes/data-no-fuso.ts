import { Pipe, PipeTransform } from '@angular/core';

type Formato = 'data' | 'hora' | 'dataHora';

const FORMATOS: Record<Formato, Intl.DateTimeFormatOptions> = {
  data: { dateStyle: 'long' },
  hora: { timeStyle: 'short' },
  dataHora: { dateStyle: 'long', timeStyle: 'short' },
};

@Pipe({ name: 'dataNoFuso' })
export class DataNoFuso implements PipeTransform {
  transform(instante: string, fusoHorario: string, formato: Formato = 'dataHora'): string {
    return new Intl.DateTimeFormat('pt-BR', {
      ...FORMATOS[formato],
      timeZone: fusoHorario,
    }).format(new Date(instante));
  }
}
