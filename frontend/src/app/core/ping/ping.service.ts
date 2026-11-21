import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

/** Miroir de PingController.PingResponse */
export interface Ping {
  message: string;
  timestamp: string;
}

/** Vérifie que le backend répond. */
@Injectable({ providedIn: 'root' })
export class PingService {
  private readonly http = inject(HttpClient);

  ping(): Observable<Ping> {
    return this.http.get<Ping>('/api/ping');
  }
}
