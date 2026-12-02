import { Pipe, PipeTransform } from '@angular/core';

const REAL = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });

@Pipe({ name: 'moeda' })
export class Moeda implements PipeTransform {
  transform(valor: number): string {
    return REAL.format(valor);
  }
}
