import { ChangeDetectionStrategy, Component, input, output, signal } from '@angular/core';

@Component({
  selector: 'byg-cancelar-agendamento',
  templateUrl: './cancelar-agendamento.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CancelarAgendamento {
  readonly enviando = input.required<boolean>();
  readonly concluido = input.required<boolean>();
  readonly confirmado = output<void>();

  protected readonly confirmando = signal(false);

  protected alternarConfirmacao(): void {
    this.confirmando.update((valor) => !valor);
  }
}
