import { Component, OnInit, inject, signal } from '@angular/core';

import { CandidatsTable } from '../components/candidats-table';
import { Candidat } from '../data/candidat';
import { CandidatsService } from '../data/candidats.service';

/** Page conteneur : récupère les candidats et les passe au composant de présentation. */
@Component({
  selector: 'app-candidats-page',
  imports: [CandidatsTable],
  template: `
    <section>
      <h2>Candidats</h2>
      @if (erreur()) {
        <p class="ko">{{ erreur() }}</p>
      }
      <app-candidats-table [candidats]="candidats()" />
    </section>
  `,
  styles: `
    section { max-width: 720px; }
    .ko { padding: 0.75rem 1rem; border-radius: 6px; background: #fde8e8; }
  `,
})
export class CandidatsPage implements OnInit {
  private readonly service = inject(CandidatsService);

  protected readonly candidats = signal<Candidat[]>([]);
  protected readonly erreur = signal<string | null>(null);

  ngOnInit(): void {
    this.service.lister().subscribe({
      next: (c) => this.candidats.set(c),
      error: () => this.erreur.set('Impossible de charger les candidats.'),
    });
  }
}
