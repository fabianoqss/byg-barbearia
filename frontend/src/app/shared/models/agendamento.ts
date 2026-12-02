export type SituacaoAgendamento = 'AGENDADO' | 'CANCELADO';

export interface DetalhesAgendamento {
  readonly id: number;
  readonly servico: string;
  readonly preco: number;
  readonly inicio: string;
  readonly fim: string;
  readonly situacao: SituacaoAgendamento;
}

export interface AgendamentoCliente extends DetalhesAgendamento {
  readonly barbeiro: string;
}

export interface AgendamentoBarbeiro extends DetalhesAgendamento {
  readonly cliente: string;
  readonly telefone: string;
}
