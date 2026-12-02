import { HttpTestingController } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { vi } from 'vitest';
import {
  BARBEIROS_API,
  CLIENTE_API,
  EXPEDIENTE_API,
  SERVICOS_API,
} from '../../testing/api.fixtures';
import {
  autenticar,
  clicar,
  configurarComponenteHttp,
  navegacaoConcluida,
  renderizar,
} from '../../testing/componente-http';

describe('Inicio', () => {
  let http: HttpTestingController;
  let harness: RouterTestingHarness;
  let elemento: HTMLElement;

  beforeEach(() => {
    http = configurarComponenteHttp();
  });

  afterEach(() => http.verify());

  async function abrir(): Promise<void> {
    harness = await RouterTestingHarness.create('/');
    elemento = harness.routeNativeElement!;
  }

  function carregarCatalogo(): void {
    http.expectOne('/api/offerings').flush(SERVICOS_API);
    http.expectOne('/api/barbers').flush(BARBEIROS_API);
    http.expectOne('/api/business-hours').flush(EXPEDIENTE_API);
  }

  it('exibe serviços, equipe e expediente da API, com intervalo e dias fechados', async () => {
    await abrir();
    expect(elemento.querySelector('#servicos')?.textContent).toContain('Carregando serviços');
    carregarCatalogo();
    await renderizar(harness);

    const servicos = elemento.querySelectorAll('#servicos article');
    expect(servicos).toHaveLength(2);
    expect(servicos[0].textContent).toMatch(/Cabelo \+ Barba\s*1 h\s*·\s*R\$\s*65,00/);
    expect(servicos[0].querySelector('a')?.getAttribute('href')).toBe('/agendar?servico=3');
    expect(elemento.querySelector('#equipe')?.textContent).toContain('Gabriel Alves Martins');
    expect(elemento.querySelector('#contato')?.textContent).toContain(
      'Segunda a sexta · 08:00–18:00',
    );
    expect(elemento.querySelector('#contato')?.textContent).toContain('Domingo · Fechado');
    expect(elemento.querySelector('#contato')?.textContent).toContain('Intervalo · 12:00–13:00');
  });

  it('mostra erro e permite repetir a consulta aos serviços', async () => {
    await abrir();
    http
      .expectOne('/api/offerings')
      .flush(null, { status: 503, statusText: 'Service Unavailable' });
    http.expectOne('/api/barbers').flush(BARBEIROS_API);
    http.expectOne('/api/business-hours').flush(EXPEDIENTE_API);
    await renderizar(harness);

    expect(elemento.querySelector('#servicos')?.textContent).toContain(
      'Não foi possível carregar os serviços.',
    );
    clicar(elemento, '#servicos button');
    await renderizar(harness);
    http.expectOne('/api/offerings').flush([]);
    await renderizar(harness);

    expect(elemento.querySelector('#servicos')?.textContent).toContain('Nenhum serviço disponível');
  });

  it('mantém links para as seções e mostra Entrar para visitantes', async () => {
    await abrir();
    carregarCatalogo();
    expect(
      Array.from(elemento.querySelectorAll('nav a'), (link) => link.getAttribute('href')),
    ).toEqual(['/#servicos', '/#equipe', '/#contato', '/login', '/agendar']);
  });

  it('repete a rolagem para uma seção cujo fragmento já está ativo', async () => {
    await abrir();
    carregarCatalogo();
    await renderizar(harness);
    const destino = elemento.querySelector<HTMLElement>('#servicos')!;
    const rolar = vi.fn();
    Object.defineProperty(destino, 'scrollIntoView', { value: rolar });

    const navegacao = navegacaoConcluida();
    clicar(elemento, 'nav a[href="/#servicos"]');
    await navegacao;
    clicar(elemento, 'nav a[href="/#servicos"]');
    expect(rolar).toHaveBeenCalledWith({ behavior: 'auto', block: 'start' });
    destino.focus();
    expect(document.activeElement).toBe(destino);
  });

  it('mostra o nome e link da sessão e encerra a sessão pelo cabeçalho', async () => {
    autenticar(http, CLIENTE_API);
    await abrir();
    carregarCatalogo();
    await renderizar(harness);
    expect(elemento.querySelector('nav')?.textContent).toContain('Ana Lima');
    expect(elemento.querySelector('nav a[href="/meus-agendamentos"]')).not.toBeNull();

    clicar(elemento, 'nav button');
    http
      .expectOne({ method: 'POST', url: '/api/auth/logout' })
      .flush(null, { status: 204, statusText: 'No Content' });
    await renderizar(harness);
    expect(elemento.querySelector('nav a[href="/login"]')?.textContent).toContain('Entrar');
  });

  it('abre o início em uma rota desconhecida', async () => {
    harness = await RouterTestingHarness.create('/rota-inexistente');
    carregarCatalogo();
    expect(TestBed.inject(Router).url).toBe('/');
  });
});
