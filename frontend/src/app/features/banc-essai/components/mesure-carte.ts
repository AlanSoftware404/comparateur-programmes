import { Component, input } from '@angular/core';

import { LIBELLES_THEMES, MesureVerifiee } from '../data/banc-essai';

/** Une mesure extraite : thème, résumé, chiffrage et résultat des vérifications. */
@Component({
  selector: 'app-mesure-carte',
  template: `
    <div class="mesure">
      <span class="theme">{{ libelleTheme() }}</span>
      <p class="resume" [title]="mesure().citation">{{ mesure().resume }}</p>
      @if (mesure().chiffrageAnnonce) {
        <p class="chiffrage" [class.ko]="mesure().statutChiffrage !== 'VERIFIE'">
          {{ mesure().statutChiffrage === 'VERIFIE' ? '✓' : '⚠' }} {{ mesure().chiffrageAnnonce }}
        </p>
      }
      @if (!mesure().citationVerifiee) {
        <p class="ko">⚠ citation non vérifiée</p>
      }
    </div>
  `,
  styles: `
    .mesure { padding: 0.35rem 0; border-bottom: 1px dashed #e3e3e3; }
    .mesure:last-child { border-bottom: none; }
    .theme { font-size: 0.7rem; background: #eef1f6; border-radius: 999px; padding: 0.05rem 0.5rem; }
    .resume { margin: 0.25rem 0 0; font-size: 0.85rem; cursor: help; }
    .chiffrage { margin: 0.2rem 0 0; font-size: 0.8rem; color: #2a6b3a; }
    .ko { color: #a60; font-size: 0.8rem; margin: 0.2rem 0 0; }
  `,
})
export class MesureCarte {
  readonly mesure = input.required<MesureVerifiee>();

  protected libelleTheme(): string {
    return LIBELLES_THEMES[this.mesure().theme] ?? this.mesure().theme;
  }
}
