import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { VinculoTelegramService } from '../../notificacoes/vinculo-telegram.service';

@Component({
  selector: 'byg-aviso-telegram',
  templateUrl: './aviso-telegram.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AvisoTelegram {
  private readonly vinculo = inject(VinculoTelegramService);

  protected readonly mensagem = this.vinculo.mensagem;

  protected dispensar(): void {
    this.vinculo.dispensarAviso();
  }
}
