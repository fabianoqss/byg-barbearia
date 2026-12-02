import { HttpErrorResponse } from '@angular/common/http';
import { DestroyRef, effect, inject, Injectable, signal, untracked } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';
import { finalize } from 'rxjs';
import { CanaisNotificacaoApi } from '../api/canais-notificacao-api.service';
import { mensagemApi } from '../api/problema-api';
import { AuthService } from '../auth/auth.service';
import { TokenTelegramPendenteService } from './token-telegram-pendente.service';

const LINK_INVALIDO = 'Link do Telegram inválido.';

@Injectable({ providedIn: 'root' })
export class VinculoTelegramService {
  private readonly destroyRef = inject(DestroyRef);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly api = inject(CanaisNotificacaoApi);
  private readonly pendente = inject(TokenTelegramPendenteService);
  private readonly enviando = signal(false);
  private readonly aviso = signal<string | null>(null);
  private ultimaTentativa: { pendencia: { readonly token: string }; navegacao: number } | null =
    null;

  readonly mensagem = this.aviso.asReadonly();

  constructor() {
    effect(() => {
      const pendencia = this.pendente.pendencia();
      const navegacao = this.router.lastSuccessfulNavigation()?.id;
      if (
        !pendencia ||
        navegacao === undefined ||
        !this.auth.autenticado() ||
        this.router.currentNavigation() ||
        this.enviando() ||
        (this.ultimaTentativa?.pendencia === pendencia &&
          this.ultimaTentativa.navegacao === navegacao)
      ) {
        return;
      }

      this.ultimaTentativa = { pendencia, navegacao };
      untracked(() => this.vincular(pendencia));
    });
  }

  dispensarAviso(): void {
    this.aviso.set(null);
  }

  private vincular(pendencia: { readonly token: string }): void {
    this.dispensarAviso();
    this.enviando.set(true);
    this.api
      .vincularTelegram(pendencia.token)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.enviando.set(false)),
      )
      .subscribe({
        next: () =>
          this.concluir(
            pendencia,
            'Telegram conectado! Você vai receber a confirmação e o lembrete por lá.',
          ),
        error: (erro: HttpErrorResponse) => {
          if (erro.status === 0 || erro.status >= 500) {
            return;
          }
          const mensagem =
            erro.status === 400
              ? LINK_INVALIDO
              : erro.status === 422
                ? mensagemApi(erro, LINK_INVALIDO)
                : null;
          this.concluir(pendencia, mensagem);
        },
      });
  }

  private concluir(pendencia: { readonly token: string }, mensagem: string | null): void {
    if (this.pendente.pendencia() === pendencia) {
      this.pendente.limpar();
      this.aviso.set(mensagem);
    }
  }
}
