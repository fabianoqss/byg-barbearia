import { HttpClient, HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { catchError, defer, finalize, map, Observable, of, tap, throwError } from 'rxjs';
import { SelecaoPendenteService } from '../agendamento/selecao-pendente.service';
import { mensagemApi } from '../api/problema-api';
import { TokenTelegramPendenteService } from '../notificacoes/token-telegram-pendente.service';
import { Papel, Usuario } from '../../shared/models/usuario';
import { AuthenticatedUser } from './authenticated-user';
import { CredenciaisLogin } from './credenciais-login';

const PAPEIS: Record<AuthenticatedUser['role'], Papel> = {
  CUSTOMER: 'CLIENTE',
  BARBER: 'BARBEIRO',
};

const CABECALHOS_LOGIN = new HttpHeaders({
  'Content-Type': 'application/x-www-form-urlencoded',
});

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly selecaoPendente = inject(SelecaoPendenteService);
  private readonly tokenTelegramPendente = inject(TokenTelegramPendenteService);
  private readonly usuarioAtual = signal<Usuario | null>(null);

  private readonly estadoConsulta = signal<{ carregando: boolean; erro: string | null }>({
    carregando: false,
    erro: null,
  });

  readonly consultaSessao = this.estadoConsulta.asReadonly();
  readonly usuario = this.usuarioAtual.asReadonly();
  readonly autenticado = computed(() => this.usuarioAtual() !== null);
  readonly papel = computed<Papel | null>(() => this.usuarioAtual()?.papel ?? null);

  login(credenciais: CredenciaisLogin): Observable<Usuario> {
    const corpo = new URLSearchParams({
      username: credenciais.identificador,
      password: credenciais.senha,
      'remember-me': credenciais.manterConectado ? 'true' : 'false',
    });

    return this.http
      .post<AuthenticatedUser>('/api/auth/login', corpo.toString(), { headers: CABECALHOS_LOGIN })
      .pipe(map((resposta) => this.definirUsuario(resposta)));
  }

  logout(): Observable<void> {
    return this.http.post<void>('/api/auth/logout', null).pipe(
      tap(() => {
        this.limparSessao();
        this.selecaoPendente.limpar();
        this.tokenTelegramPendente.limpar();
      }),
    );
  }

  carregarSessao(): Observable<Usuario | null> {
    return defer(() => {
      const sessaoAnterior = this.usuarioAtual();
      this.estadoConsulta.set({ carregando: true, erro: null });

      return this.http.get<AuthenticatedUser>('/api/auth/me').pipe(
        map((resposta) =>
          this.usuarioAtual() === sessaoAnterior
            ? this.definirUsuario(resposta)
            : this.usuarioAtual(),
        ),
        catchError((erro: unknown) => {
          if (this.usuarioAtual() !== sessaoAnterior) {
            return of(this.usuarioAtual());
          }
          this.limparSessao();
          if (erro instanceof HttpErrorResponse && erro.status === 401) {
            return of(null);
          }
          this.estadoConsulta.set({
            carregando: false,
            erro: mensagemApi(erro, 'Não foi possível verificar sua sessão.'),
          });
          return throwError(() => erro);
        }),
        finalize(() => this.estadoConsulta.update((estado) => ({ ...estado, carregando: false }))),
      );
    });
  }

  limparSessao(): void {
    this.usuarioAtual.set(null);
  }

  private definirUsuario(resposta: AuthenticatedUser): Usuario {
    const usuario: Usuario = {
      id: resposta.id,
      nome: resposta.name,
      email: resposta.email,
      papel: PAPEIS[resposta.role],
    };
    this.usuarioAtual.set(usuario);
    this.estadoConsulta.set({ carregando: false, erro: null });
    return usuario;
  }
}
