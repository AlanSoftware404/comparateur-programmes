import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

import { StatutBackend } from './core/statut-backend/statut-backend';

/** Coquille de l'application : en-tête, navigation et zone de contenu, sans logique ni appel HTTP. */
@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, StatutBackend],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {}
