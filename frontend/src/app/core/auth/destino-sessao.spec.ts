import { redirecionamentoInterno } from './destino-sessao';

describe('redirecionamentoInterno', () => {
  it.each([
    '/agendar',
    '/agendar?servico=1#horario',
    '/corte%20barba',
    '/agendar?filtro=Cabelo e Barba',
    '/',
  ])('preserva o destino interno %s', (destino) =>
    expect(redirecionamentoInterno(destino)).toBe(destino),
  );

  it.each([
    null,
    '',
    'painel',
    'https://exemplo.com',
    '//exemplo.com',
    '/\\exemplo.com',
    '/%2Fexemplo.com',
    '/%5Cexemplo.com',
    '/\n/exemplo.com',
    '/%00/exemplo.com',
    '/%ZZ',
  ])('rejeita o destino inválido %s', (destino) =>
    expect(redirecionamentoInterno(destino)).toBeNull(),
  );
});
