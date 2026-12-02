import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { NavigationEnd, provideRouter, Router } from '@angular/router';
import { filter, firstValueFrom } from 'rxjs';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from '../app.routes';
import { AuthService } from '../core/auth/auth.service';
import { authInterceptor } from '../core/auth/auth.interceptor';
import { AuthenticatedUser } from '../core/auth/authenticated-user';

export function configurarComponenteHttp(): HttpTestingController {
  TestBed.configureTestingModule({
    providers: [
      provideRouter(routes),
      provideHttpClient(withInterceptors([authInterceptor])),
      provideHttpClientTesting(),
    ],
  });
  return TestBed.inject(HttpTestingController);
}

export function autenticar(http: HttpTestingController, usuario: AuthenticatedUser): void {
  TestBed.inject(AuthService).carregarSessao().subscribe();
  http.expectOne('/api/auth/me').flush(usuario);
}

export async function renderizar(harness: RouterTestingHarness): Promise<void> {
  await Promise.resolve();
  harness.detectChanges();
  await Promise.resolve();
  harness.detectChanges();
}

export function preencherCampo(elemento: HTMLElement, id: string, valor: string): void {
  const campo = elemento.querySelector<HTMLInputElement>(`#${id}`)!;
  campo.value = valor;
  campo.dispatchEvent(new Event('input'));
  campo.dispatchEvent(new Event('blur'));
}

export function clicar(elemento: HTMLElement, seletor: string): void {
  elemento.querySelector<HTMLElement>(seletor)!.click();
}

export function navegacaoConcluida(): Promise<NavigationEnd> {
  return firstValueFrom(
    TestBed.inject(Router).events.pipe(filter((evento) => evento instanceof NavigationEnd)),
  );
}
