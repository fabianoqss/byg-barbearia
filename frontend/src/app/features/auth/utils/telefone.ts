export function telefoneEmDigitos(valor: string): string {
  return valor.replace(/\D/g, '');
}

export function normalizarIdentificador(valor: string): string {
  const identificador = valor.trim();
  if (identificador.includes('@')) {
    return identificador;
  }

  const telefone = telefoneEmDigitos(identificador);
  return telefone.length > 11 && telefone.startsWith('55') ? telefone.slice(2) : telefone;
}
