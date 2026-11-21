import { Component } from '@angular/core';

import { StatutBackend } from './core/statut-backend/statut-backend';
import { CandidatsPage } from './features/candidats/pages/candidats-page';

/** Coquille de l'application : mise en page générale, sans logique ni appel HTTP. */
@Component({
  selector: 'app-root',
  imports: [StatutBackend, CandidatsPage],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {}
