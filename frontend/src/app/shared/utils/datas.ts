const FORMATOS_DATA = new Map<string, Intl.DateTimeFormat>();

export function dataNoFuso(referencia: Date, fusoHorario: string): string {
  let formato = FORMATOS_DATA.get(fusoHorario);
  if (!formato) {
    formato = new Intl.DateTimeFormat('en-CA', {
      timeZone: fusoHorario,
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
    });
    FORMATOS_DATA.set(fusoHorario, formato);
  }
  const partes = formato.formatToParts(referencia);
  const campos = new Map(partes.map(({ type, value }) => [type, value]));
  return `${campos.get('year')}-${campos.get('month')}-${campos.get('day')}`;
}

export function dataCivil(data: string): Date {
  return new Date(`${data}T00:00:00Z`);
}

export function dataCivilValida(data: string): boolean {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(data)) {
    return false;
  }

  const referencia = dataCivil(data);
  return !Number.isNaN(referencia.getTime()) && referencia.toISOString().slice(0, 10) === data;
}

export function somarDias(data: string, quantidade: number): string {
  const referencia = dataCivil(data);
  referencia.setUTCDate(referencia.getUTCDate() + quantidade);
  return referencia.toISOString().slice(0, 10);
}
