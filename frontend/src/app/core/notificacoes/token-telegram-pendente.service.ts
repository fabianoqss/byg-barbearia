import { DOCUMENT } from '@angular/common';
import { inject, Injectable, signal } from '@angular/core';

const CHAVE = 'byg.telegram.pendente';
const FORMATO_TOKEN = /^[A-Za-z0-9_-]{43}$/;

function tokenValido(token: string | null): token is string {
  return token?.length === 43 && FORMATO_TOKEN.test(token);
}

@Injectable({ providedIn: 'root' })
export class TokenTelegramPendenteService {
  private readonly documento = inject(DOCUMENT);
  private readonly estado = signal<{ readonly token: string } | null>(this.restaurar());

  readonly pendencia = this.estado.asReadonly();

  salvar(token: string): void {
    if (!tokenValido(token) || this.estado()?.token === token) {
      return;
    }
    this.estado.set({ token });
    try {
      this.documento.defaultView?.sessionStorage.setItem(CHAVE, token);
    } catch {}
  }

  limpar(): void {
    this.estado.set(null);
    try {
      this.documento.defaultView?.sessionStorage.removeItem(CHAVE);
    } catch {}
  }

  private restaurar(): { token: string } | null {
    try {
      const token = this.documento.defaultView?.sessionStorage.getItem(CHAVE) ?? null;
      return tokenValido(token) ? { token } : null;
    } catch {
      return null;
    }
  }
}
