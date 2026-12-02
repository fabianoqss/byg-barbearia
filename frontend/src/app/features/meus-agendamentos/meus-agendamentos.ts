import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { AgendamentosApi } from '../../core/api/agendamentos-api.service';
import { BarbeariaApi } from '../../core/api/barbearia-api.service';
import { Cancelamentos } from '../../core/api/cancelamentos.service';
import { erroConsulta } from '../../core/api/problema-api';
import { Navegacao } from '../../core/layout/navegacao/navegacao';
import { AgendamentoCliente } from '../../shared/models/agendamento';
import { DataNoFuso } from '../../shared/pipes/data-no-fuso';
import { Moeda } from '../../shared/pipes/moeda';
import { CancelarAgendamento } from '../../shared/ui/cancelar-agendamento/cancelar-agendamento';
import { EstadoConsulta } from '../../shared/ui/estado-consulta/estado-consulta';
import { listasIguais } from '../../shared/utils/listas-iguais';
import { podeCancelar } from '../../shared/utils/pode-cancelar';
import { relogio } from '../../shared/utils/relogio';

function agendamentosIguais(anterior: AgendamentoCliente, atual: AgendamentoCliente): boolean {
  return (
    anterior === atual ||
    (anterior.id === atual.id &&
      anterior.servico === atual.servico &&
      anterior.preco === atual.preco &&
      anterior.inicio === atual.inicio &&
      anterior.fim === atual.fim &&
      anterior.situacao === atual.situacao &&
      anterior.barbeiro === atual.barbeiro)
  );
}

@Component({
  selector: 'byg-meus-agendamentos',
  imports: [CancelarAgendamento, DataNoFuso, EstadoConsulta, Moeda, Navegacao, RouterLink],
  templateUrl: './meus-agendamentos.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
  providers: [Cancelamentos],
})
export class MeusAgendamentos {
  private readonly cancelamentos = inject(Cancelamentos);
  private readonly agenda = inject(AgendamentosApi);
  private readonly barbearia = inject(BarbeariaApi);
  private readonly agora = relogio();

  protected readonly erroConsulta = erroConsulta;
  protected readonly estadoCancelamentos = this.cancelamentos.estado;
  protected readonly aviso = signal<{ texto: string; erro: boolean } | null>(null);
  protected readonly expediente = rxResource({ stream: () => this.barbearia.obterExpediente() });
  protected readonly agendamentos = rxResource({ stream: () => this.agenda.listarDoCliente() });
  protected readonly grupos = computed(
    () => {
      const proximos: AgendamentoCliente[] = [];
      const historico: AgendamentoCliente[] = [];
      const agora = this.agora();

      if (this.agendamentos.hasValue()) {
        for (const agendamento of this.agendamentos.value()) {
          (podeCancelar(agendamento, agora) ? proximos : historico).push(agendamento);
        }
      }

      proximos.sort(
        (primeiro, segundo) => Date.parse(primeiro.inicio) - Date.parse(segundo.inicio),
      );
      return [
        {
          titulo: 'Próximos',
          itens: proximos,
          permitirCancelamento: true,
          vazio: 'Você não tem próximos agendamentos.',
        },
        {
          titulo: 'Histórico',
          itens: historico,
          permitirCancelamento: false,
          vazio: 'Seu histórico está vazio.',
        },
      ];
    },
    {
      equal: (anterior, atual) =>
        listasIguais(anterior, atual, (primeiro, segundo) =>
          listasIguais(primeiro.itens, segundo.itens, agendamentosIguais),
        ),
    },
  );

  protected cancelar(id: number): void {
    this.aviso.set(null);
    this.cancelamentos.cancelar(id, ({ erro, recarregar }) => {
      this.aviso.set({ texto: erro ?? 'Agendamento cancelado.', erro: erro !== null });
      if (recarregar) {
        this.agendamentos.reload();
      }
    });
  }
}
