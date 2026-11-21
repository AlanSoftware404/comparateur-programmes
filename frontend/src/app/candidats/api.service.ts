import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { Candidat, Ping } from './candidat';

/**
 * Appels vers le backend. Les URLs sont relatives (/api/...) :
 * en dev, le proxy Angular (proxy.conf.json) les redirige vers localhost:8080.
 */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);

  ping(): Observable<Ping> {
    return this.http.get<Ping>('/api/ping');
  }

  candidats(): Observable<Candidat[]> {
    return this.http.get<Candidat[]>('/api/candidats');
  }
}
