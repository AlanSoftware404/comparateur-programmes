import { DecimalPipe, PercentPipe } from '@angular/common';
import { Component, input } from '@angular/core';

import { CouvertureModele } from '../data/banc-essai';

/** Une carte par modèle : exhaustivité (couverture des passages), coût et durée. Présentation seule. */
@Component({
  selector: 'app-couverture-modeles',
  imports: [PercentPipe, DecimalPipe],
  template: `
    <div class="cartes">
      @for (c of couvertures(); track c.modele) {
        <article [class.echec]="c.erreur">
          <h3>{{ c.modele }}</h3>
          @if (c.erreur) {
            <p class="erreur">Échec : {{ c.erreur }}</p>
          } @else {
            <p class="taux">{{ c.taux | percent: '1.0-0' }}</p>
            <p>{{ c.passagesCouverts }}/{{ c.totalPassages }} passages couverts</p>
            <p>{{ c.nbMesures }} mesures</p>
            <p>{{ c.coutUsd | number: '1.3-4' }} $ · {{ c.dureeMs / 1000 | number: '1.0-0' }} s</p>
            @if (c.nbNonLocalisees > 0) {
              <p class="alerte">{{ c.nbNonLocalisees }} citation(s) introuvable(s)</p>
            }
          }
        </article>
      }
    </div>
  `,
  styles: `
    .cartes { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 0.75rem; }
    article { border: 1px solid #ddd; border-radius: 8px; padding: 0.75rem 1rem; }
    article.echec { background: #f6f6f6; color: #666; }
    h3 { margin: 0 0 0.25rem; font-size: 1rem; }
    p { margin: 0.15rem 0; font-size: 0.9rem; }
    .taux { font-size: 1.8rem; font-weight: 600; }
    .erreur { color: #a33; word-break: break-word; }
    .alerte { color: #a60; }
  `,
})
export class CouvertureModeles {
  readonly couvertures = input.required<CouvertureModele[]>();
}
