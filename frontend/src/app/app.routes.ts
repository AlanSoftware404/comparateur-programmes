import { Routes } from '@angular/router';

import { CandidatsPage } from './features/candidats/pages/candidats-page';

export const routes: Routes = [
  { path: '', component: CandidatsPage, title: 'Comparateur de programmes' },
  {
    path: 'banc-essai',
    loadComponent: () => import('./features/banc-essai/pages/comparaison-page').then((m) => m.ComparaisonPage),
    title: "Banc d'essai — comparaison des modèles",
  },
  { path: '**', redirectTo: '' },
];
