import { DOCUMENT, NgTemplateOutlet } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  inject,
  input,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { BARBEARIA } from '../../../shared/constants/barbearia';
import { mensagemApi } from '../../api/problema-api';
import { AuthService } from '../../auth/auth.service';
import { inicioDoPapel } from '../../auth/destino-sessao';

@Component({
  selector: 'byg-navegacao',
  imports: [NgTemplateOutlet, RouterLink],
  templateUrl: './navegacao.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Navegacao {
  private readonly documento = inject(DOCUMENT);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  private readonly auth = inject(AuthService);

  readonly inicio = input(false);

  protected readonly barbearia = BARBEARIA;
  protected readonly usuario = this.auth.usuario;
  protected readonly inicioDoPapel = inicioDoPapel;
  protected readonly saindo = signal(false);
  protected readonly erro = signal<string | null>(null);

  protected rolarPara(fragmento: string): void {
    if (this.inicio() && this.router.parseUrl(this.router.url).fragment === fragmento) {
      this.documento
        .getElementById(fragmento)
        ?.scrollIntoView({ behavior: 'auto', block: 'start' });
    }
  }

  protected sair(): void {
    if (this.saindo()) {
      return;
    }

    this.erro.set(null);
    this.saindo.set(true);
    this.auth
      .logout()
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.saindo.set(false)),
      )
      .subscribe({
        next: () => void this.router.navigateByUrl('/'),
        error: (erro: unknown) => {
          if (!this.auth.autenticado()) {
            void this.router.navigateByUrl('/');
            return;
          }
          this.erro.set(mensagemApi(erro, 'Não foi possível sair. Tente novamente.'));
        },
      });
  }
}
