import { HttpErrorResponse } from '@angular/common/http';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  inject,
  linkedSignal,
  signal,
} from '@angular/core';
import { rxResource, takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { distinctUntilChanged, finalize, map, tap } from 'rxjs';
import {
  SelecaoPendente,
  SelecaoPendenteService,
} from '../../../core/agendamento/selecao-pendente.service';
import { AgendamentosApi } from '../../../core/api/agendamentos-api.service';
import { BarbeariaApi } from '../../../core/api/barbearia-api.service';
import { erroConsulta, mensagemApi } from '../../../core/api/problema-api';
import { AuthService } from '../../../core/auth/auth.service';
import { Navegacao } from '../../../core/layout/navegacao/navegacao';
import { TokenTelegramPendenteService } from '../../../core/notificacoes/token-telegram-pendente.service';
import { AgendamentoCliente } from '../../../shared/models/agendamento';
import { DataNoFuso } from '../../../shared/pipes/data-no-fuso';
import { Duracao } from '../../../shared/pipes/duracao';
import { Moeda } from '../../../shared/pipes/moeda';
import { EstadoConsulta } from '../../../shared/ui/estado-consulta/estado-consulta';
import { dataNoFuso } from '../../../shared/utils/datas';
import { listasIguais } from '../../../shared/utils/listas-iguais';
import { relogio } from '../../../shared/utils/relogio';
import { gerarDias } from '../utils/gerar-dias';

@Component({
  selector: 'byg-agendar',
  imports: [DataNoFuso, Duracao, EstadoConsulta, Moeda, Navegacao, RouterLink],
  templateUrl: './agendar.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Agendar {
  private readonly auth = inject(AuthService);
  private readonly rota = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  private readonly barbearia = inject(BarbeariaApi);
  private readonly agenda = inject(AgendamentosApi);
  private readonly selecaoPendente = inject(SelecaoPendenteService);
  private readonly agora = relogio();
  private readonly servicoNaUrl = toSignal(
    this.rota.queryParamMap.pipe(
      map((p) => p.get('servico')),
      distinctUntilChanged(),
      tap((id) => {
        if (id !== null) {
          this.selecaoPendente.limpar();
        }
      }),
    ),
    { requireSync: true },
  );
  private readonly pendente = this.restaurarPendente();

  protected readonly servicos = rxResource({ stream: () => this.barbearia.listarServicos() });
  protected readonly barbeiros = rxResource({ stream: () => this.barbearia.listarBarbeiros() });
  protected readonly expediente = rxResource({ stream: () => this.barbearia.obterExpediente() });
  protected readonly erroConsulta = erroConsulta;
  protected readonly autenticado = this.auth.autenticado;
  protected readonly telegramPendente = inject(TokenTelegramPendenteService).pendencia;
  protected readonly barbeiroLogado = computed(() => this.auth.papel() === 'BARBEIRO');
  protected readonly fusoHorario = computed(() =>
    this.expediente.hasValue() ? this.expediente.value().fusoHorario : null,
  );
  private readonly hoje = computed(() => {
    const fuso = this.fusoHorario();
    return fuso ? dataNoFuso(new Date(this.agora()), fuso) : null;
  });
  protected readonly dias = computed(() => {
    const hoje = this.hoje();
    return hoje && this.expediente.hasValue() ? gerarDias(hoje, this.expediente.value()) : [];
  });

  private readonly servicoId = linkedSignal(() => {
    const id = this.servicoNaUrl();
    return id === null ? (this.pendente?.servicoId ?? null) : Number(id);
  });
  private readonly barbeiroId = signal(this.pendente?.barbeiroId ?? null);
  private readonly data = signal(this.pendente?.data ?? null);

  protected readonly servicoSelecionado = computed(() =>
    this.servicos.hasValue()
      ? this.servicos.value().find(({ id }) => id === this.servicoId())
      : undefined,
  );
  protected readonly barbeiroSelecionado = computed(() =>
    this.barbeiros.hasValue()
      ? this.barbeiros.value().find(({ id }) => id === this.barbeiroId())
      : undefined,
  );
  protected readonly diaSelecionado = computed(() =>
    this.dias().find(({ data }) => data === this.data()),
  );

  protected readonly consulta = computed(
    () => {
      const servicoId = this.servicoSelecionado()?.id;
      const barbeiroId = this.barbeiroSelecionado()?.id;
      const data = this.diaSelecionado()?.data;
      return servicoId && barbeiroId && data ? { servicoId, barbeiroId, data } : undefined;
    },
    {
      equal: (anterior, atual) =>
        anterior?.servicoId === atual?.servicoId &&
        anterior?.barbeiroId === atual?.barbeiroId &&
        anterior?.data === atual?.data,
    },
  );

  protected readonly horarios = rxResource({
    params: this.consulta,
    stream: ({ params }) => this.agenda.listarHorarios(params),
  });

  protected readonly horariosFuturos = computed(
    () => {
      if (!this.horarios.hasValue() || this.horarios.isLoading()) {
        return null;
      }

      const agora = this.agora();
      return this.horarios.value().filter(({ inicio }) => Date.parse(inicio) > agora);
    },
    {
      equal: (anterior, atual) =>
        anterior === atual ||
        (anterior !== null &&
          atual !== null &&
          listasIguais(anterior, atual, (a, b) => a.inicio === b.inicio && a.hora === b.hora)),
    },
  );

  private readonly inicio = linkedSignal({
    source: () => ({ servicoNaUrl: this.servicoNaUrl(), horarios: this.horariosFuturos() }),
    computation: ({ servicoNaUrl, horarios }, anterior): string | null => {
      const selecao = anterior
        ? anterior.source.servicoNaUrl === servicoNaUrl
          ? anterior.value
          : null
        : servicoNaUrl === null
          ? (this.pendente?.inicio ?? null)
          : null;
      return !horarios || horarios.some(({ inicio }) => inicio === selecao) ? selecao : null;
    },
  });
  protected readonly horarioSelecionado = computed(() => {
    const selecao = this.inicio();
    return this.horariosFuturos()?.find(({ inicio }) => inicio === selecao);
  });

  protected readonly agendamento = signal<AgendamentoCliente | null>(null);
  protected readonly enviando = signal(false);
  protected readonly erroEnvio = signal<string | null>(null);

  protected selecionarServico(id: number): void {
    if (id !== this.servicoId()) {
      this.servicoId.set(id);
      this.erroEnvio.set(null);
    }
  }

  protected selecionarBarbeiro(id: number): void {
    if (id !== this.barbeiroId()) {
      this.barbeiroId.set(id);
      this.limparHorario();
    }
  }

  protected selecionarDia(data: string): void {
    if (data !== this.data()) {
      this.data.set(data);
      this.limparHorario();
    }
  }

  protected selecionarHorario(inicio: string): void {
    this.inicio.set(inicio);
    this.erroEnvio.set(null);
  }

  protected salvarPendente(): void {
    const consulta = this.consulta();
    const horario = this.horarioSelecionado();
    if (consulta && horario) {
      this.selecaoPendente.salvar({ ...consulta, inicio: horario.inicio });
    }
  }

  protected confirmar(): void {
    const consulta = this.consulta();
    const horario = this.horarioSelecionado();
    if (!consulta || !horario || this.enviando() || this.barbeiroLogado() || this.agendamento()) {
      return;
    }
    const selecao = { ...consulta, inicio: horario.inicio };
    if (!this.auth.autenticado()) {
      this.irParaLogin(selecao);
      return;
    }

    this.erroEnvio.set(null);
    this.enviando.set(true);
    this.agenda
      .criar(consulta.barbeiroId, consulta.servicoId, horario.inicio)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.enviando.set(false)),
      )
      .subscribe({
        next: (agendamento) => this.agendamento.set(agendamento),
        error: (erro: unknown) => {
          if (erro instanceof HttpErrorResponse) {
            if (erro.status === 401) {
              this.irParaLogin(selecao);
              return;
            }
            if (erro.status === 409 || erro.status === 422) {
              this.inicio.set(null);
              this.horarios.reload();
            }
          }
          this.erroEnvio.set(
            mensagemApi(erro, 'Não foi possível confirmar o agendamento. Tente novamente.'),
          );
        },
      });
  }

  private irParaLogin(selecao: SelecaoPendente): void {
    this.selecaoPendente.salvar(selecao);
    void this.router.navigate(['/login'], { queryParams: { redirect: '/agendar' } });
  }

  private restaurarPendente(): SelecaoPendente | null {
    if (this.servicoNaUrl() !== null) {
      return null;
    }
    if (this.auth.papel() === 'BARBEIRO') {
      this.selecaoPendente.limpar();
      return null;
    }
    return this.auth.papel() === 'CLIENTE' ? this.selecaoPendente.consumir() : null;
  }

  private limparHorario(): void {
    this.inicio.set(null);
    this.erroEnvio.set(null);
  }
}
