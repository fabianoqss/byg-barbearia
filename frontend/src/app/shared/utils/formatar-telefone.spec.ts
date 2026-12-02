import { formatarTelefone } from './formatar-telefone';

describe('formatarTelefone', () => {
  it.each([
    ['11910000003', '(11) 91000-0003'],
    ['8333334444', '(83) 3333-4444'],
    ['', ''],
    ['123', '123'],
    ['55 11910000003', '55 11910000003'],
  ])('formata %s como %s', (telefone, esperado) => {
    expect(formatarTelefone(telefone)).toBe(esperado);
  });
});
