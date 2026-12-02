import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';
import { normalizarIdentificador } from '../utils/telefone';

const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const CARACTERES_DE_TELEFONE = /^[\d\s()+-]+$/;
const TELEFONE_BRASILEIRO = /^\d{10,11}$/;

export const emailOuTelefoneValidator: ValidatorFn = (
  control: AbstractControl<string>,
): ValidationErrors | null => {
  const valor = (control.value ?? '').trim();

  if (!control.value || EMAIL.test(valor) || ehTelefoneBrasileiro(valor)) {
    return null;
  }

  return { emailOuTelefone: true };
};

function ehTelefoneBrasileiro(valor: string): boolean {
  return (
    CARACTERES_DE_TELEFONE.test(valor) && TELEFONE_BRASILEIRO.test(normalizarIdentificador(valor))
  );
}
