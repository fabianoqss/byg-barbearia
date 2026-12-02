import { DetalhesAgendamento } from '../models/agendamento';

export function podeCancelar(agendamento: DetalhesAgendamento, agora: number): boolean {
  return agendamento.situacao === 'AGENDADO' && Date.parse(agendamento.inicio) > agora;
}
