import { Papel } from '../../shared/models/usuario';

export function inicioDoPapel(papel: Papel): string {
  return papel === 'CLIENTE' ? '/meus-agendamentos' : '/painel';
}

export function redirecionamentoInterno(destino: string | null): string | null {
  if (!destino?.startsWith('/') || /[\\\x00-\x1f\x7f]/.test(destino)) {
    return null;
  }

  const caminho = destino.split(/[?#]/, 1)[0];
  try {
    const decodificado = decodeURIComponent(caminho);
    return /^\/[\/\\]/.test(decodificado) || /[\\\x00-\x1f\x7f]/.test(decodificado)
      ? null
      : destino;
  } catch {
    return null;
  }
}
