import { ChangeDetectionStrategy, Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import {
  NonNullableFormBuilder,
  ReactiveFormsModule,
  ValidatorFn,
  Validators,
} from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { finalize, map, of, switchMap, tap } from 'rxjs';
import { mensagemApi, problemaApi } from '../../../core/api/problema-api';
import { AuthService } from '../../../core/auth/auth.service';
import { inicioDoPapel, redirecionamentoInterno } from '../../../core/auth/destino-sessao';
import { ClientesApi } from '../services/clientes-api.service';
import { telefoneEmDigitos } from '../utils/telefone';

type CampoCadastro = 'nome' | 'email' | 'telefone' | 'senha' | 'confirmacao';

const CAMPOS_API = new Map<string, CampoCadastro>([
  ['name', 'nome'],
  ['email', 'email'],
  ['phone', 'telefone'],
  ['password', 'senha'],
]);

const validarTelefone: ValidatorFn = ({ value }) =>
  !value || (/^[\d\s()-]+$/.test(value) && /^\d{10,11}$/.test(telefoneEmDigitos(value)))
    ? null
    : { telefone: true };

const validarConfirmacao: ValidatorFn = (form) =>
  form.get('senha')?.value === form.get('confirmacao')?.value ? null : { confirmacao: true };

@Component({
  selector: 'byg-cadastro',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './cadastro.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Cadastro {
  private readonly formBuilder = inject(NonNullableFormBuilder);
  private readonly api = inject(ClientesApi);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly destino = toSignal(
    inject(ActivatedRoute).queryParamMap.pipe(
      map((p) => redirecionamentoInterno(p.get('redirect'))),
    ),
    { requireSync: true },
  );
  protected readonly enviando = signal(false);
  protected readonly cadastroConcluido = signal(false);
  protected readonly erro = signal<string | null>(null);
  protected readonly campos: ReadonlyArray<{
    id: CampoCadastro;
    rotulo: string;
    tipo: string;
    autocomplete: string;
    mensagem: string;
  }> = [
    {
      id: 'nome',
      rotulo: 'Nome',
      tipo: 'text',
      autocomplete: 'name',
      mensagem: 'Informe um nome de até 100 caracteres.',
    },
    {
      id: 'email',
      rotulo: 'E-mail',
      tipo: 'email',
      autocomplete: 'email',
      mensagem: 'Informe um e-mail válido.',
    },
    {
      id: 'telefone',
      rotulo: 'Telefone',
      tipo: 'tel',
      autocomplete: 'tel-national',
      mensagem: 'Informe um telefone com DDD e 10 ou 11 dígitos.',
    },
    {
      id: 'senha',
      rotulo: 'Senha',
      tipo: 'password',
      autocomplete: 'new-password',
      mensagem: 'Informe uma senha de 8 a 72 caracteres.',
    },
    {
      id: 'confirmacao',
      rotulo: 'Confirmar senha',
      tipo: 'password',
      autocomplete: 'new-password',
      mensagem: 'As senhas devem ser iguais.',
    },
  ];

  protected readonly form = this.formBuilder.group(
    {
      nome: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(100)]],
      email: ['', [Validators.required, Validators.email]],
      telefone: ['', [Validators.required, validarTelefone]],
      senha: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]],
      confirmacao: ['', Validators.required],
    },
    { validators: validarConfirmacao },
  );

  protected campoInvalido(campo: CampoCadastro): boolean {
    const controle = this.form.controls[campo];
    return (
      controle.touched &&
      (controle.invalid || (campo === 'confirmacao' && this.form.hasError('confirmacao')))
    );
  }

  protected idsDescricao(campo: CampoCadastro): string | null {
    const ids: string[] = [];
    if (campo === 'telefone') {
      ids.push('telefone-dica');
    }
    if (this.campoInvalido(campo)) {
      ids.push(`${campo}-erro`);
    }
    return ids.join(' ') || null;
  }

  protected errosDoCampo(campo: CampoCadastro, alternativa: string): readonly string[] {
    return this.form.controls[campo].getError('api') ?? [alternativa];
  }

  protected cadastrar(): void {
    if (this.enviando()) {
      return;
    }
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const { nome, email, telefone, senha } = this.form.getRawValue();
    const solicitacao = this.cadastroConcluido()
      ? of(undefined)
      : this.api
          .criar({ nome: nome.trim(), email, telefone: telefoneEmDigitos(telefone), senha })
          .pipe(tap(() => this.cadastroConcluido.set(true)));

    this.erro.set(null);
    this.enviando.set(true);
    solicitacao
      .pipe(
        switchMap(() => this.auth.login({ identificador: email, senha, manterConectado: false })),
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.enviando.set(false)),
      )
      .subscribe({
        next: ({ papel }) => {
          this.form.reset();
          void this.router.navigateByUrl(this.destino() ?? inicioDoPapel(papel));
        },
        error: (erro: unknown) => this.mostrarErros(erro),
      });
  }

  private mostrarErros(erro: unknown): void {
    if (this.cadastroConcluido()) {
      this.erro.set(
        `Sua conta foi criada. ${mensagemApi(erro, 'Não foi possível entrar. Tente novamente.')}`,
      );
      return;
    }

    this.erro.set(mensagemApi(erro, 'Não foi possível criar a conta. Tente novamente.'));
    for (const { field, message } of problemaApi(erro).errors ?? []) {
      const campo = CAMPOS_API.get(field);
      if (campo) {
        const controle = this.form.controls[campo];
        const mensagens = controle.getError('api') ?? [];
        controle.setErrors({ ...controle.errors, api: [...mensagens, message] });
        controle.markAsTouched();
      }
    }
  }
}
