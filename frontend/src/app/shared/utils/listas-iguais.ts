export function listasIguais<T>(
  anterior: readonly T[],
  atual: readonly T[],
  iguais: (primeiro: T, segundo: T) => boolean = Object.is,
): boolean {
  return (
    anterior.length === atual.length &&
    anterior.every((item, indice) => iguais(item, atual[indice]))
  );
}
