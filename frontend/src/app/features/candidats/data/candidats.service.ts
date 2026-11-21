import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { Candidat } from './candidat';

/** Accès à l'API des candidats. URL relative : en dev, proxy.conf.json la redirige vers localhost:8080. */
@Injectable({ providedIn: 'root' })
export class CandidatsService {
  private readonly http = inject(HttpClient);

  lister(): Observable<Candidat[]> {
    return this.http.get<Candidat[]>('/api/candidats');
  }
}
