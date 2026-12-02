import { toSignal } from '@angular/core/rxjs-interop';
import { map, timer } from 'rxjs';

const INTERVALO_MS = 30_000;

export function relogio() {
  return toSignal(timer(INTERVALO_MS, INTERVALO_MS).pipe(map(() => Date.now())), {
    initialValue: Date.now(),
  });
}
