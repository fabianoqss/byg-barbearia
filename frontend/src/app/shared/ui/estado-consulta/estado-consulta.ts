import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';

@Component({
  selector: 'byg-estado-consulta',
  templateUrl: './estado-consulta.html',
  host: { class: 'contents' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EstadoConsulta {
  readonly carregando = input.required<boolean>();
  readonly erro = input.required<string | null>();
  readonly mensagem = input.required<string>();
  readonly tentarNovamente = output<void>();
}
