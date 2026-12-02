import { HttpErrorResponse } from '@angular/common/http';
import { DestroyRef, inject, Injectable, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { AgendamentosApi } from './agendamentos-api.service';
import { mensagemApi } from './problema-api';

type Andamento = 'enviando' | 'concluido';

interface ResultadoCancelamento {
  readonly erro: string | null;
  readonly recarregar: boolean;
}

@Injectable()
export class Cancelamentos {
  private readonly agenda = inject(AgendamentosApi);
  private readonly destroyRef = inject(DestroyRef);
  private readonly andamento = signal<Partial<Record<number, Andamento>>>({});

  readonly estado = this.andamento.asReadonly();

  cancelar(id: number, aoFinalizar: (resultado: ResultadoCancelamento) => void): void {
    if (this.andamento()[id]) {
      return;
    }

    this.andamento.update((atual) => ({ ...atual, [id]: 'enviando' }));
    this.agenda
      .cancelar(id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.andamento.update((atual) => ({ ...atual, [id]: 'concluido' }));
          aoFinalizar({ erro: null, recarregar: true });
        },
        error: (erro: unknown) => {
          this.andamento.update((atual) => ({ ...atual, [id]: undefined }));
          aoFinalizar({
            erro: mensagemApi(erro, 'Não foi possível cancelar. Tente novamente.'),
            recarregar:
              erro instanceof HttpErrorResponse && (erro.status === 404 || erro.status === 409),
          });
        },
      });
  }
}
