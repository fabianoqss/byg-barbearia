export function formatarTelefone(telefone: string): string {
  const partes = /^(\d{2})(\d{4,5})(\d{4})$/.exec(telefone);
  if (!partes) {
    return telefone;
  }

  const [, ddd, prefixo, sufixo] = partes;
  return `(${ddd}) ${prefixo}-${sufixo}`;
}
