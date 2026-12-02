import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { SelecaoPendenteService } from '../agendamento/selecao-pendente.service';
import { AuthService } from './auth.service';

const USUARIO_RESPONSE = {
  id: 17,
  name: 'Fabiano',
  email: 'fabiano@example.com',
  role: 'CUSTOMER' as const,
};
const CHAVE = 'byg.agendamento.pendente';
const SELECAO = {
  barbeiroId: 1,
  servicoId: 3,
  data: '2026-12-03',
  inicio: '2026-12-03T15:00:00-03:00',
};

describe('AuthService', () => {
  let service: AuthService;
  let http: HttpTestingController;
  let pendente: SelecaoPendenteService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), AuthService],
    });
    service = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
    pendente = TestBed.inject(SelecaoPendenteService);
  });

  afterEach(() => {
    sessionStorage.removeItem(CHAVE);
    http.verify();
  });

  it('envia login urlencoded, mantém a sessão e envia remember-me=true', () => {
    let usuarioRecebido;
    service
      .login({ identificador: 'fabiano@example.com', senha: 'p@ss +/ç', manterConectado: true })
      .subscribe((usuario) => (usuarioRecebido = usuario));

    const requisicao = http.expectOne('/api/auth/login');
    expect(requisicao.request.method).toBe('POST');
    expect(requisicao.request.headers.get('Content-Type')).toBe(
      'application/x-www-form-urlencoded',
    );
    expect(new URLSearchParams(requisicao.request.body)).toEqual(
      new URLSearchParams({
        username: 'fabiano@example.com',
        password: 'p@ss +/ç',
        'remember-me': 'true',
      }),
    );

    requisicao.flush(USUARIO_RESPONSE);

    expect(usuarioRecebido).toEqual({
      id: 17,
      nome: 'Fabiano',
      email: 'fabiano@example.com',
      papel: 'CLIENTE',
    });
    expect(service.usuario()).toEqual({
      id: 17,
      nome: 'Fabiano',
      email: 'fabiano@example.com',
      papel: 'CLIENTE',
    });
    expect(service.autenticado()).toBe(true);
    expect(service.papel()).toBe('CLIENTE');
  });

  it('envia remember-me=false quando não deve manter a sessão', () => {
    service
      .login({ identificador: '83999999999', senha: 'senha', manterConectado: false })
      .subscribe();

    const requisicao = http.expectOne('/api/auth/login');
    expect(new URLSearchParams(requisicao.request.body).get('remember-me')).toBe('false');
    requisicao.flush(USUARIO_RESPONSE);
  });

  it('propaga 401 no login sem guardar usuário', () => {
    let status = 0;
    service
      .login({ identificador: 'fabiano@example.com', senha: 'incorreta', manterConectado: false })
      .subscribe({ error: (erro: { status: number }) => (status = erro.status) });

    http
      .expectOne('/api/auth/login')
      .flush({ title: 'Unauthorized', status: 401 }, { status: 401, statusText: 'Unauthorized' });

    expect(status).toBe(401);
    expect(service.usuario()).toBeNull();
  });

  it('carrega uma sessão existente por /api/auth/me', () => {
    let usuarioRecebido;
    service.carregarSessao().subscribe((usuario) => (usuarioRecebido = usuario));

    http.expectOne('/api/auth/me').flush(USUARIO_RESPONSE);

    expect(usuarioRecebido).toEqual({
      id: 17,
      nome: 'Fabiano',
      email: 'fabiano@example.com',
      papel: 'CLIENTE',
    });
    expect(service.autenticado()).toBe(true);
  });

  it('trata 401 da sessão como visitante e preserva a seleção pendente', () => {
    pendente.salvar(SELECAO);
    let resultado: unknown = 'pendente';
    service.carregarSessao().subscribe((usuario) => (resultado = usuario));

    http
      .expectOne('/api/auth/me')
      .flush({ title: 'Unauthorized', status: 401 }, { status: 401, statusText: 'Unauthorized' });

    expect(resultado).toBeNull();
    expect(service.autenticado()).toBe(false);
    expect(JSON.parse(sessionStorage.getItem(CHAVE)!)).toEqual(SELECAO);
    expect(pendente.consumir()).toEqual(SELECAO);
  });

  it('encerra a sessão e limpa a seleção pendente após logout 204', () => {
    service
      .login({ identificador: 'fabiano@example.com', senha: 'senha', manterConectado: false })
      .subscribe();
    http.expectOne('/api/auth/login').flush(USUARIO_RESPONSE);
    pendente.salvar(SELECAO);
    service.logout().subscribe();

    const requisicao = http.expectOne('/api/auth/logout');
    expect(requisicao.request.method).toBe('POST');
    expect(sessionStorage.getItem(CHAVE)).not.toBeNull();
    requisicao.flush(null, { status: 204, statusText: 'No Content' });

    expect(service.usuario()).toBeNull();
    expect(service.autenticado()).toBe(false);
    expect(service.papel()).toBeNull();
    expect(sessionStorage.getItem(CHAVE)).toBeNull();
    expect(pendente.consumir()).toBeNull();
  });
});
