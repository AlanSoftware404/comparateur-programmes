import { TestBed } from '@angular/core/testing';

import { CouvertureModele, MesureVerifiee, Passage } from '../data/banc-essai';
import { TableauPassages } from './tableau-passages';

const mesure: MesureVerifiee = {
  theme: 'RETRAITES',
  resume: 'Retour de la retraite à 60 ans.',
  citation: 'Nous ramènerons l’âge de départ à 60 ans.',
  chiffrageAnnonce: null,
  citationVerifiee: true,
  statutChiffrage: 'AUCUN',
};

function couverture(modele: string, erreur: string | null = null): CouvertureModele {
  return { modele, passagesCouverts: 1, totalPassages: 1, taux: 1, nbMesures: 1, nbNonLocalisees: 0,
    coutUsd: 0, dureeMs: 0, erreur };
}

describe('TableauPassages', () => {
  it('signale un passage manqué et distingue un modèle en échec', async () => {
    const passages: Passage[] = [{ numero: 1, extrait: 'Nous ramènerons…', mesuresParModele: { sonnet: [mesure] } }];
    const fixture = TestBed.createComponent(TableauPassages);
    fixture.componentRef.setInput('passages', passages);
    fixture.componentRef.setInput('modeles', ['sonnet', 'haiku', 'gpt-sol']);
    fixture.componentRef.setInput('couvertures', [couverture('sonnet'), couverture('haiku'), couverture('gpt-sol', 'Request failed')]);
    await fixture.whenStable();

    const html = fixture.nativeElement as HTMLElement;
    expect(html.textContent).toContain('Retraites');
    expect(html.textContent).toContain('Retour de la retraite à 60 ans.');
    expect(html.querySelectorAll('td.manque').length).toBe(1); // haiku
    expect(html.querySelectorAll('td.vide').length).toBe(1); // gpt-sol en échec
    expect(html.textContent).toContain('(échec)');
  });
});
