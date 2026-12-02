import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { App } from './app';
import { AuthService } from './core/auth/auth.service';

describe('App', () => {
  it('permite recuperar a sessão se a consulta inicial falhar', async () => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    const http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(App);
    const elemento: HTMLElement = fixture.nativeElement;
    TestBed.inject(AuthService)
      .carregarSessao()
      .subscribe({ error: () => undefined });
    http.expectOne('/api/auth/me').flush(null, { status: 503, statusText: 'Service Unavailable' });
    await fixture.whenStable();

    expect(elemento.querySelector('[role="status"]')?.textContent).toContain(
      'Não foi possível verificar sua sessão.',
    );
    elemento.querySelector('button')!.click();
    const req = http.expectOne({ method: 'GET', url: '/api/auth/me' });
    fixture.detectChanges();
    expect(elemento.querySelector('[role="status"]')?.textContent).toContain('Verificando sessão');

    req.flush(null, { status: 401, statusText: 'Unauthorized' });
    await fixture.whenStable();
    expect(elemento.querySelector('button')).toBeNull();
    http.verify();
  });
});
