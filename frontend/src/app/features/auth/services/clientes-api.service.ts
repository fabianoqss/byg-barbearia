import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { map, Observable } from 'rxjs';
import { CreateCustomer } from './clientes.dto';

interface DadosCadastro {
  readonly nome: string;
  readonly email: string;
  readonly telefone: string;
  readonly senha: string;
}

@Injectable({ providedIn: 'root' })
export class ClientesApi {
  private readonly http = inject(HttpClient);

  criar({ nome, email, telefone, senha }: DadosCadastro): Observable<void> {
    const corpo: CreateCustomer = { name: nome, email, phone: telefone, password: senha };
    return this.http.post<unknown>('/api/customers', corpo).pipe(map(() => undefined));
  }
}
