import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { BarbeariaApi } from '../../core/api/barbearia-api.service';
import { erroConsulta } from '../../core/api/problema-api';
import { Navegacao } from '../../core/layout/navegacao/navegacao';
import { BARBEARIA } from '../../shared/constants/barbearia';
import { Duracao } from '../../shared/pipes/duracao';
import { Moeda } from '../../shared/pipes/moeda';
import { EstadoConsulta } from '../../shared/ui/estado-consulta/estado-consulta';
import { faixa, formatarExpediente } from './utils/formatar-expediente';

@Component({
  selector: 'byg-inicio',
  imports: [Duracao, EstadoConsulta, Moeda, Navegacao, RouterLink],
  templateUrl: './inicio.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Inicio {
  private readonly api = inject(BarbeariaApi);

  protected readonly barbearia = BARBEARIA;
  protected readonly servicos = rxResource({ stream: () => this.api.listarServicos() });
  protected readonly barbeiros = rxResource({ stream: () => this.api.listarBarbeiros() });
  protected readonly expediente = rxResource({ stream: () => this.api.obterExpediente() });
  protected readonly horarios = computed(() =>
    this.expediente.hasValue() ? formatarExpediente(this.expediente.value()) : [],
  );
  protected readonly erroConsulta = erroConsulta;
  protected readonly faixa = faixa;
}
