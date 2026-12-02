import { ChangeDetectionStrategy, Component, DestroyRef, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth/auth.service';
import { AvisoTelegram } from './core/layout/aviso-telegram/aviso-telegram';

@Component({
  imports: [AvisoTelegram, RouterOutlet],
  selector: 'byg-root',
  templateUrl: './app.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class App {
  private readonly auth = inject(AuthService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly consultaSessao = this.auth.consultaSessao;

  protected consultarSessao(): void {
    if (!this.consultaSessao().carregando) {
      this.auth
        .carregarSessao()
        .pipe(takeUntilDestroyed(this.destroyRef))
        .subscribe({
          error: () => undefined,
        });
    }
  }
}
