import { ChangeDetectionStrategy, Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { finalize, map } from 'rxjs';
import { mensagemApi } from '../../../core/api/problema-api';
import { AuthService } from '../../../core/auth/auth.service';
import { inicioDoPapel, redirecionamentoInterno } from '../../../core/auth/destino-sessao';
import { BARBEARIA } from '../../../shared/constants/barbearia';
import { normalizarIdentificador } from '../utils/telefone';
import { emailOuTelefoneValidator } from '../validators/email-ou-telefone.validator';

type CampoLogin = 'login' | 'senha';

@Component({
  selector: 'byg-login',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './login.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Login {
  private readonly formBuilder = inject(NonNullableFormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly destino = toSignal(
    inject(ActivatedRoute).queryParamMap.pipe(
      map((p) => redirecionamentoInterno(p.get('redirect'))),
    ),
    { requireSync: true },
  );
  protected readonly barbearia = BARBEARIA;
  protected readonly senhaVisivel = signal(false);
  protected readonly enviando = signal(false);
  protected readonly erro = signal<string | null>(null);

  protected readonly form = this.formBuilder.group({
    login: ['', [Validators.required, emailOuTelefoneValidator]],
    senha: ['', Validators.required],
    manterConectado: [false],
  });

  protected alternarVisibilidadeSenha(): void {
    this.senhaVisivel.update((visivel) => !visivel);
  }

  protected campoInvalido(campo: CampoLogin): boolean {
    const control = this.form.controls[campo];
    return control.invalid && control.touched;
  }

  protected entrar(): void {
    if (this.enviando()) {
      return;
    }
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const { login, senha, manterConectado } = this.form.getRawValue();
    this.erro.set(null);
    this.enviando.set(true);
    this.auth
      .login({ identificador: normalizarIdentificador(login), senha, manterConectado })
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.enviando.set(false)),
      )
      .subscribe({
        next: ({ papel }) => {
          this.form.controls.senha.reset();
          void this.router.navigateByUrl(this.destino() ?? inicioDoPapel(papel));
        },
        error: (erro: unknown) =>
          this.erro.set(mensagemApi(erro, 'Não foi possível entrar. Tente novamente.')),
      });
  }
}
