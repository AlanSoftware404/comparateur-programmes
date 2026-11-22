import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { ComparaisonExtractions, ResumeRapport } from './banc-essai';

/** Lecture des rapports du banc d'essai (outil de développement). */
@Injectable({ providedIn: 'root' })
export class BancEssaiService {
  private readonly http = inject(HttpClient);

  rapports(): Observable<ResumeRapport[]> {
    return this.http.get<ResumeRapport[]>('/api/banc-essai/rapports');
  }

  comparaison(dossier: string, fichier: string, repetition: number): Observable<ComparaisonExtractions> {
    const params = new HttpParams().set('fichier', fichier).set('repetition', repetition);
    return this.http.get<ComparaisonExtractions>(
      `/api/banc-essai/rapports/${encodeURIComponent(dossier)}/comparaison`,
      { params },
    );
  }
}
