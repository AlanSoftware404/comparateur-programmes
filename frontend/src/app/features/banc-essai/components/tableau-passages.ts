import { Component, computed, input } from '@angular/core';

import { CouvertureModele, Passage } from '../data/banc-essai';
import { MesureCarte } from './mesure-carte';

/**
 * Tableau passages × modèles : chaque ligne est un passage du programme,
 * chaque colonne ce qu'un modèle en a extrait (ou rien). Présentation seule.
 */
@Component({
  selector: 'app-tableau-passages',
  imports: [MesureCarte],
  template: `
    <div class="defilement">
      <table>
        <thead>
          <tr>
            <th class="passage">Passage du programme</th>
            @for (m of modeles(); track m) {
              <th>{{ m }}@if (enEchec().has(m)) { <span class="echec"> (échec)</span> }</th>
            }
          </tr>
        </thead>
        <tbody>
          @for (p of passages(); track p.numero) {
            <tr>
              <td class="passage" [title]="p.extrait">
                <span class="numero">#{{ p.numero }}</span> {{ extraitCourt(p.extrait) }}
              </td>
              @for (m of modeles(); track m) {
                @if (enEchec().has(m)) {
                  <td class="vide">—</td>
                } @else if (p.mesuresParModele[m]; as mesures) {
                  <td>
                    @for (mesure of mesures; track $index) {
                      <app-mesure-carte [mesure]="mesure" />
                    }
                  </td>
                } @else {
                  <td class="manque">Non trouvé</td>
                }
              }
            </tr>
          } @empty {
            <tr><td [attr.colspan]="modeles().length + 1">Aucun passage à afficher.</td></tr>
          }
        </tbody>
      </table>
    </div>
  `,
  styles: `
    .defilement { overflow-x: auto; }
    table { border-collapse: collapse; width: 100%; min-width: 900px; }
    th, td { border: 1px solid #e3e3e3; padding: 0.5rem; vertical-align: top; text-align: left; }
    th { background: #f6f6f6; position: sticky; top: 0; }
    .passage { width: 28%; font-size: 0.8rem; color: #444; }
    .numero { font-weight: 600; color: #1a1a1a; }
    .manque { background: #fdecec; color: #a33; font-weight: 600; text-align: center; vertical-align: middle; }
    .vide { color: #aaa; text-align: center; }
    .echec { color: #a33; font-weight: normal; }
  `,
})
export class TableauPassages {
  readonly passages = input.required<Passage[]>();
  readonly modeles = input.required<string[]>();
  readonly couvertures = input.required<CouvertureModele[]>();

  protected readonly enEchec = computed(
    () => new Set(this.couvertures().filter((c) => c.erreur).map((c) => c.modele)),
  );

  protected extraitCourt(extrait: string): string {
    return extrait.length > 220 ? extrait.slice(0, 220) + '…' : extrait;
  }
}
