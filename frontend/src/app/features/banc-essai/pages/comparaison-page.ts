import { Component, OnInit, computed, inject, signal } from '@angular/core';

import { CouvertureModeles } from '../components/couverture-modeles';
import { MesureCarte } from '../components/mesure-carte';
import { TableauPassages } from '../components/tableau-passages';
import { ComparaisonExtractions, ResumeRapport } from '../data/banc-essai';
import { BancEssaiService } from '../data/banc-essai.service';

/**
 * Page de test : compare ce que chaque modèle a extrait d'un même programme, passage par passage.
 * Conteneur : charge les rapports et la comparaison, gère les choix et le filtre.
 */
@Component({
  selector: 'app-comparaison-page',
  imports: [CouvertureModeles, TableauPassages, MesureCarte],
  template: `
    <h2>Banc d'essai — comparaison des modèles</h2>

    @if (erreur()) {
      <p class="ko">{{ erreur() }}</p>
    }

    @if (rapports().length === 0 && !chargement()) {
      <p>Aucun rapport de banc d'essai lisible dans <code>donnees/rapports/</code>.</p>
    } @else {
      <div class="choix">
        <label>
          Rapport
          <select (change)="choisirRapport($any($event.target).value)">
            @for (r of rapports(); track r.dossier) {
              <option [value]="r.dossier" [selected]="r.dossier === rapport()?.dossier">
                {{ r.horodatage }} — {{ r.modeles.length }} modèles, {{ r.coutTotalUsd }} $
              </option>
            }
          </select>
        </label>
        @if (rapport(); as r) {
          <label>
            Fichier
            <select (change)="choisirFichier($any($event.target).value)">
              @for (f of r.fichiers; track f) {
                <option [value]="f" [selected]="f === fichier()">{{ f }}</option>
              }
            </select>
          </label>
          @if (r.repetitions > 1) {
            <label>
              Répétition
              <select (change)="choisirRepetition(+$any($event.target).value)">
                @for (n of repetitionsPossibles(); track n) {
                  <option [value]="n" [selected]="n === repetition()">{{ n }}</option>
                }
              </select>
            </label>
          }
        }
        <label class="case">
          <input type="checkbox" [checked]="seulementManques()" (change)="seulementManques.set($any($event.target).checked)" />
          Seulement les passages manqués par au moins un modèle
        </label>
      </div>
    }

    @if (chargement()) {
      <p>Chargement…</p>
    }

    @if (comparaison(); as c) {
      <app-couverture-modeles [couvertures]="c.couvertures" />
      <p class="note">
        Un passage = un endroit du programme où au moins un modèle a trouvé une mesure (citations qui se chevauchent).
        La couverture mesure l'exhaustivité ; un passage manqué par tous les modèles n'apparaît pas.
        Survoler un résumé affiche la citation exacte.
      </p>
      <app-tableau-passages [passages]="passagesAffiches()" [modeles]="c.modeles" [couvertures]="c.couvertures" />

      @if (modelesNonLocalises().length > 0) {
        <h3>Mesures dont la citation est introuvable dans le texte</h3>
        @for (m of modelesNonLocalises(); track m) {
          <h4>{{ m }}</h4>
          @for (mesure of c.nonLocalisees[m]; track $index) {
            <app-mesure-carte [mesure]="mesure" />
          }
        }
      }
    }
  `,
  styles: `
    .choix { display: flex; flex-wrap: wrap; gap: 1rem; align-items: end; margin-bottom: 1rem; }
    label { display: flex; flex-direction: column; font-size: 0.85rem; gap: 0.25rem; }
    label.case { flex-direction: row; align-items: center; }
    select { padding: 0.3rem; max-width: 420px; }
    .note { font-size: 0.8rem; color: #666; margin: 0.75rem 0; }
    .ko { padding: 0.75rem 1rem; border-radius: 6px; background: #fde8e8; }
  `,
})
export class ComparaisonPage implements OnInit {
  private readonly service = inject(BancEssaiService);

  protected readonly rapports = signal<ResumeRapport[]>([]);
  protected readonly rapport = signal<ResumeRapport | null>(null);
  protected readonly fichier = signal<string | null>(null);
  protected readonly repetition = signal(1);
  protected readonly comparaison = signal<ComparaisonExtractions | null>(null);
  protected readonly seulementManques = signal(false);
  protected readonly chargement = signal(false);
  protected readonly erreur = signal<string | null>(null);

  protected readonly repetitionsPossibles = computed(() =>
    Array.from({ length: this.rapport()?.repetitions ?? 1 }, (_, i) => i + 1),
  );

  protected readonly passagesAffiches = computed(() => {
    const c = this.comparaison();
    if (!c) {
      return [];
    }
    if (!this.seulementManques()) {
      return c.passages;
    }
    const reussis = c.couvertures.filter((cv) => !cv.erreur).map((cv) => cv.modele);
    return c.passages.filter((p) => reussis.some((m) => !p.mesuresParModele[m]));
  });

  protected readonly modelesNonLocalises = computed(() =>
    Object.keys(this.comparaison()?.nonLocalisees ?? {}),
  );

  ngOnInit(): void {
    this.chargement.set(true);
    this.service.rapports().subscribe({
      next: (rapports) => {
        this.rapports.set(rapports);
        this.chargement.set(false);
        if (rapports.length > 0) {
          this.choisirRapport(rapports[0].dossier);
        }
      },
      error: () => this.echec('Impossible de charger la liste des rapports.'),
    });
  }

  protected choisirRapport(dossier: string): void {
    const rapport = this.rapports().find((r) => r.dossier === dossier) ?? null;
    this.rapport.set(rapport);
    this.repetition.set(1);
    this.choisirFichier(rapport?.fichiers[0] ?? null);
  }

  protected choisirFichier(fichier: string | null): void {
    this.fichier.set(fichier);
    this.charger();
  }

  protected choisirRepetition(repetition: number): void {
    this.repetition.set(repetition);
    this.charger();
  }

  private charger(): void {
    const rapport = this.rapport();
    const fichier = this.fichier();
    this.comparaison.set(null);
    if (!rapport || !fichier) {
      return;
    }
    this.chargement.set(true);
    this.erreur.set(null);
    this.service.comparaison(rapport.dossier, fichier, this.repetition()).subscribe({
      next: (c) => {
        this.comparaison.set(c);
        this.chargement.set(false);
      },
      error: (e) => this.echec(e?.error?.erreur ?? 'Impossible de charger la comparaison.'),
    });
  }

  private echec(message: string): void {
    this.erreur.set(message);
    this.chargement.set(false);
  }
}
