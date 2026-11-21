import { TestBed } from '@angular/core/testing';

import { CandidatsTable } from './candidats-table';

describe('CandidatsTable', () => {
  it('affiche un message quand la liste est vide', async () => {
    const fixture = TestBed.createComponent(CandidatsTable);
    fixture.componentRef.setInput('candidats', []);
    await fixture.whenStable();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Aucun candidat chargé.');
  });

  it('affiche le statut du programme', async () => {
    const fixture = TestBed.createComponent(CandidatsTable);
    fixture.componentRef.setInput('candidats', [
      { id: 'b', nom: 'Candidat B', parti: 'Parti fictif 2', programmePublie: false },
    ]);
    await fixture.whenStable();

    const texte = (fixture.nativeElement as HTMLElement).textContent;
    expect(texte).toContain('Candidat B');
    expect(texte).toContain('Pas encore');
  });
});
