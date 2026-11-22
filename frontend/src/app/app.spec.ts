import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Router, provideRouter } from '@angular/router';

import { App } from './app';
import { routes } from './app.routes';

describe('App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter(routes)],
    }).compileComponents();
  });

  it('affiche le statut du backend et la page des candidats par défaut', async () => {
    const fixture = TestBed.createComponent(App);
    const http = TestBed.inject(HttpTestingController);
    await TestBed.inject(Router).navigateByUrl('/');
    fixture.detectChanges();

    http.expectOne('/api/ping').flush({ message: 'Le backend répond', timestamp: new Date().toISOString() });
    http.expectOne('/api/candidats').flush([
      { id: 'x', nom: 'Candidat X', parti: 'Parti fictif', programmePublie: true },
    ]);
    await fixture.whenStable();

    const html = fixture.nativeElement as HTMLElement;
    expect(html.textContent).toContain('Le backend répond');
    expect(html.textContent).toContain('Candidat X');
    expect(html.textContent).toContain("Banc d'essai");
    http.verify();
  });
});
