import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { map, Observable } from 'rxjs';
import { Barbeiro } from '../../shared/models/barbeiro';
import { HorarioFuncionamento } from '../../shared/models/horario-funcionamento';
import { Servico } from '../../shared/models/servico';
import { Barber, BusinessHours, DayOfWeek, Offering } from './barbearia.dto';

const DIAS_DA_SEMANA: Record<DayOfWeek, number> = {
  SUNDAY: 0,
  MONDAY: 1,
  TUESDAY: 2,
  WEDNESDAY: 3,
  THURSDAY: 4,
  FRIDAY: 5,
  SATURDAY: 6,
};

@Injectable({ providedIn: 'root' })
export class BarbeariaApi {
  private readonly http = inject(HttpClient);

  listarServicos(): Observable<Servico[]> {
    return this.http.get<Offering[]>('/api/offerings').pipe(
      map((ofertas) =>
        ofertas.map(({ id, name, durationMinutes, price }) => ({
          id,
          nome: name,
          duracaoMinutos: durationMinutes,
          preco: price,
        })),
      ),
    );
  }

  listarBarbeiros(): Observable<Barbeiro[]> {
    return this.http.get<Barber[]>('/api/barbers').pipe(
      map((barbeiros) =>
        barbeiros.map(({ id, name }) => {
          const partes = name.trim().split(/\s+/);
          const iniciais = [partes[0], ...(partes.length > 1 ? [partes.at(-1)!] : [])]
            .map((parte) => Array.from(parte)[0] ?? '')
            .join('')
            .toLocaleUpperCase('pt-BR');
          return { id, nome: name, iniciais };
        }),
      ),
    );
  }

  obterExpediente(): Observable<HorarioFuncionamento> {
    return this.http.get<BusinessHours>('/api/business-hours').pipe(
      map(({ timeZone, bookingWindowDays, days, breaks }) => ({
        fusoHorario: timeZone,
        diasDaJanela: bookingWindowDays,
        diasAbertos: days.map(({ dayOfWeek, opensAt, closesAt }) => ({
          diaDaSemana: DIAS_DA_SEMANA[dayOfWeek],
          expediente: { inicio: opensAt, fim: closesAt },
        })),
        intervalos: breaks.map(({ startsAt, endsAt }) => ({ inicio: startsAt, fim: endsAt })),
      })),
    );
  }
}
