import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class CanaisNotificacaoApi {
  private readonly http = inject(HttpClient);

  vincularTelegram(token: string): Observable<void> {
    return this.http.post<void>('/api/notification-channels/telegram', { token });
  }
}
