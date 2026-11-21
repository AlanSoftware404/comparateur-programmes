import { Component, input } from '@angular/core';

import { Candidat } from '../data/candidat';

/** Composant de présentation : affiche la liste reçue, sans aucun appel HTTP. */
@Component({
  selector: 'app-candidats-table',
  template: `
    <table>
      <thead>
        <tr><th>Nom</th><th>Parti</th><th>Programme</th></tr>
      </thead>
      <tbody>
        @for (c of candidats(); track c.id) {
          <tr>
            <td>{{ c.nom }}</td>
            <td>{{ c.parti }}</td>
            <td>{{ c.programmePublie ? 'Publié' : 'Pas encore' }}</td>
          </tr>
        } @empty {
          <tr><td colspan="3">Aucun candidat chargé.</td></tr>
        }
      </tbody>
    </table>
  `,
  styles: `
    table { width: 100%; border-collapse: collapse; }
    th, td { text-align: left; padding: 0.5rem; border-bottom: 1px solid #ddd; }
  `,
})
export class CandidatsTable {
  readonly candidats = input.required<Candidat[]>();
}
