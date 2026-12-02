import { DOCUMENT } from '@angular/common';
import { inject, Injectable } from '@angular/core';
import { dataCivilValida } from '../../shared/utils/datas';
import { ConsultaDisponibilidade } from '../api/agendamentos-api.service';

export interface SelecaoPendente extends ConsultaDisponibilidade {
  readonly inicio: string;
}

const CHAVE = 'byg.agendamento.pendente';
const INSTANTE_ISO =
  /^\d{4}-\d{2}-\d{2}T(?:[01]\d|2[0-3]):[0-5]\d(?::[0-5]\d(?:\.\d+)?)?(?:Z|[+-](?:[01]\d|2[0-3]):[0-5]\d)$/;

@Injectable({ providedIn: 'root' })
export class SelecaoPendenteService {
  private readonly documento = inject(DOCUMENT);
  private selecao: SelecaoPendente | null = null;

  salvar(selecao: SelecaoPendente): void {
    const valida = this.validar(selecao);
    if (!valida) {
      this.limpar();
      return;
    }

    this.selecao = valida;
    try {
      this.documento.defaultView?.sessionStorage.setItem(CHAVE, JSON.stringify(valida));
    } catch {}
  }

  consumir(): SelecaoPendente | null {
    try {
      if (this.selecao) {
        return this.selecao;
      }

      const item = this.documento.defaultView?.sessionStorage.getItem(CHAVE);
      return item ? this.validar(JSON.parse(item)) : null;
    } catch {
      return null;
    } finally {
      this.limpar();
    }
  }

  limpar(): void {
    this.selecao = null;
    try {
      this.documento.defaultView?.sessionStorage.removeItem(CHAVE);
    } catch {}
  }

  private validar(dados: unknown): SelecaoPendente | null {
    if (!dados || typeof dados !== 'object' || Array.isArray(dados)) {
      return null;
    }

    const { barbeiroId, servicoId, data, inicio } = dados as Partial<
      Record<keyof SelecaoPendente, unknown>
    >;
    if (
      typeof barbeiroId !== 'number' ||
      !Number.isSafeInteger(barbeiroId) ||
      barbeiroId < 1 ||
      typeof servicoId !== 'number' ||
      !Number.isSafeInteger(servicoId) ||
      servicoId < 1 ||
      typeof data !== 'string' ||
      !dataCivilValida(data) ||
      typeof inicio !== 'string' ||
      !INSTANTE_ISO.test(inicio) ||
      !dataCivilValida(inicio.slice(0, 10)) ||
      !Number.isFinite(Date.parse(inicio))
    ) {
      return null;
    }

    return { barbeiroId, servicoId, data, inicio };
  }
}
