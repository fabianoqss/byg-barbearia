import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { AgendamentosApi } from '../../core/api/agendamentos-api.service';
import { BarbeariaApi } from '../../core/api/barbearia-api.service';
import { Cancelamentos } from '../../core/api/cancelamentos.service';
import { erroConsulta } from '../../core/api/problema-api';
import { Navegacao } from '../../core/layout/navegacao/navegacao';
import { DataNoFuso } from '../../shared/pipes/data-no-fuso';
import { Moeda } from '../../shared/pipes/moeda';
import { CancelarAgendamento } from '../../shared/ui/cancelar-agendamento/cancelar-agendamento';
import { EstadoConsulta } from '../../shared/ui/estado-consulta/estado-consulta';
import { dataCivilValida, dataNoFuso, somarDias } from '../../shared/utils/datas';
import { formatarTelefone } from '../../shared/utils/formatar-telefone';
import { listasIguais } from '../../shared/utils/listas-iguais';
import { podeCancelar } from '../../shared/utils/pode-cancelar';
import { relogio } from '../../shared/utils/relogio';

@Component({
  selector: 'byg-painel',
  imports: [CancelarAgendamento, DataNoFuso, EstadoConsulta, Moeda, Navegacao],
  templateUrl: './painel.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
  providers: [Cancelamentos],
})
export class Painel {
  private readonly cancelamentos = inject(Cancelamentos);
  private readonly agenda = inject(AgendamentosApi);
  private readonly barbearia = inject(BarbeariaApi);
  private readonly dataEscolhida = signal<string | null>(null);
  private readonly agora = relogio();

  protected readonly erroConsulta = erroConsulta;
  protected readonly formatarTelefone = formatarTelefone;
  protected readonly estadoCancelamentos = this.cancelamentos.estado;
  protected readonly aviso = signal<{ texto: string; erro: boolean } | null>(null);
  protected readonly expediente = rxResource({ stream: () => this.barbearia.obterExpediente() });
  protected readonly fusoHorario = computed(() =>
    this.expediente.hasValue() ? this.expediente.value().fusoHorario : null,
  );
  protected readonly data = computed(() => {
    const fuso = this.fusoHorario();
    return fuso ? (this.dataEscolhida() ?? dataNoFuso(new Date(this.agora()), fuso)) : undefined;
  });

  protected readonly agendamentos = rxResource({
    params: this.data,
    stream: ({ params }) => this.agenda.listarDoBarbeiro(params),
  });
  protected readonly lista = computed(() =>
    this.agendamentos.hasValue()
      ? [...this.agendamentos.value()].sort(
          (primeiro, segundo) => Date.parse(primeiro.inicio) - Date.parse(segundo.inicio),
        )
      : [],
  );
  protected readonly idsCancelaveis = computed(
    () => {
      const agora = this.agora();
      return this.lista()
        .filter((agendamento) => podeCancelar(agendamento, agora))
        .map(({ id }) => id);
    },
    { equal: listasIguais },
  );
  protected readonly total = computed(() => {
    const agendados = this.lista().filter(({ situacao }) => situacao === 'AGENDADO');
    const centavos = agendados.reduce((soma, { preco }) => soma + Math.round(preco * 100), 0);
    return { agendados: agendados.length, receita: centavos / 100 };
  });

  protected mudarDia(deslocamento: number): void {
    const data = this.data();
    if (data) {
      this.definirData(somarDias(data, deslocamento));
    }
  }

  protected selecionarData(campo: HTMLInputElement): void {
    if (dataCivilValida(campo.value)) {
      this.definirData(campo.value);
    } else {
      campo.value = this.data() ?? '';
    }
  }

  protected cancelar(id: number): void {
    const data = this.data();
    this.aviso.set(null);
    this.cancelamentos.cancelar(id, ({ erro, recarregar }) => {
      this.aviso.set({ texto: erro ?? 'Agendamento cancelado.', erro: erro !== null });
      if (recarregar && this.data() === data) {
        this.agendamentos.reload();
      }
    });
  }

  private definirData(data: string): void {
    this.aviso.set(null);
    this.dataEscolhida.set(data);
  }
}
