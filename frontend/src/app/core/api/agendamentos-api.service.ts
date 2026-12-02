import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { map, Observable } from 'rxjs';
import {
  AgendamentoBarbeiro,
  AgendamentoCliente,
  DetalhesAgendamento,
  SituacaoAgendamento,
} from '../../shared/models/agendamento';
import { Appointment, Availability, BarberAppointment, CreateAppointment } from './agendamento.dto';

export interface ConsultaDisponibilidade {
  readonly servicoId: number;
  readonly barbeiroId: number;
  readonly data: string;
}

export interface HorarioDisponivel {
  readonly inicio: string;
  readonly hora: string;
}

const SITUACOES: Record<Appointment['status'], SituacaoAgendamento> = {
  SCHEDULED: 'AGENDADO',
  CANCELLED: 'CANCELADO',
};

function mapearDetalhes(dto: Appointment | BarberAppointment): DetalhesAgendamento {
  return {
    id: dto.id,
    servico: dto.offeringName,
    preco: dto.price,
    inicio: dto.startAt,
    fim: dto.endAt,
    situacao: SITUACOES[dto.status],
  };
}

function mapearAgendamentoCliente(dto: Appointment): AgendamentoCliente {
  return { ...mapearDetalhes(dto), barbeiro: dto.barberName };
}

@Injectable({ providedIn: 'root' })
export class AgendamentosApi {
  private readonly http = inject(HttpClient);

  listarHorarios({
    barbeiroId,
    servicoId,
    data,
  }: ConsultaDisponibilidade): Observable<HorarioDisponivel[]> {
    return this.http
      .get<Availability>(`/api/barbers/${barbeiroId}/availability`, {
        params: { date: data, offeringId: servicoId },
      })
      .pipe(
        map(({ slots }) => slots.map(({ startAt, time }) => ({ inicio: startAt, hora: time }))),
      );
  }

  criar(barbeiroId: number, servicoId: number, inicio: string): Observable<AgendamentoCliente> {
    const corpo: CreateAppointment = {
      barberId: barbeiroId,
      offeringId: servicoId,
      startAt: inicio,
    };
    return this.http
      .post<Appointment>('/api/appointments', corpo)
      .pipe(map(mapearAgendamentoCliente));
  }

  listarDoCliente(): Observable<AgendamentoCliente[]> {
    return this.http
      .get<Appointment[]>('/api/appointments/me')
      .pipe(map((agendamentos) => agendamentos.map(mapearAgendamentoCliente)));
  }

  listarDoBarbeiro(data: string): Observable<AgendamentoBarbeiro[]> {
    return this.http
      .get<BarberAppointment[]>('/api/appointments/barber', { params: { date: data } })
      .pipe(
        map((agendamentos) =>
          agendamentos.map((dto) => ({
            ...mapearDetalhes(dto),
            cliente: dto.customerName,
            telefone: dto.customerPhone,
          })),
        ),
      );
  }

  cancelar(id: number): Observable<void> {
    return this.http.patch<void>(`/api/appointments/${id}/cancel`, null);
  }
}
