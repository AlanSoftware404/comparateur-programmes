/** Miroirs des records Java du package fr.comparateur.bancessai.domaine (et extraction.domaine). */

export type StatutChiffrage = 'AUCUN' | 'VERIFIE' | 'NON_VERIFIE';

export interface MesureVerifiee {
  theme: string;
  resume: string;
  citation: string;
  chiffrageAnnonce: string | null;
  citationVerifiee: boolean;
  statutChiffrage: StatutChiffrage | null;
}

export interface ResumeRapport {
  dossier: string;
  horodatage: string;
  fichiers: string[];
  modeles: string[];
  repetitions: number;
  coutTotalUsd: number;
}

export interface CouvertureModele {
  modele: string;
  passagesCouverts: number;
  totalPassages: number;
  taux: number;
  nbMesures: number;
  nbNonLocalisees: number;
  coutUsd: number;
  dureeMs: number;
  erreur: string | null;
}

export interface Passage {
  numero: number;
  extrait: string;
  mesuresParModele: Record<string, MesureVerifiee[]>;
}

export interface ComparaisonExtractions {
  dossier: string;
  fichier: string;
  repetition: number;
  modeles: string[];
  couvertures: CouvertureModele[];
  passages: Passage[];
  nonLocalisees: Record<string, MesureVerifiee[]>;
}

/** Libellés lisibles des thèmes (enum Java Theme). */
export const LIBELLES_THEMES: Record<string, string> = {
  ECONOMIE_FISCALITE: 'Économie et fiscalité',
  EMPLOI_TRAVAIL: 'Emploi et travail',
  RETRAITES: 'Retraites',
  SANTE: 'Santé',
  EDUCATION: 'Éducation',
  ECOLOGIE_ENERGIE: 'Écologie et énergie',
  SECURITE_JUSTICE: 'Sécurité et justice',
  IMMIGRATION: 'Immigration',
  LOGEMENT: 'Logement',
  INSTITUTIONS_DEMOCRATIE: 'Institutions et démocratie',
  INTERNATIONAL_DEFENSE: 'International et défense',
  AGRICULTURE: 'Agriculture',
  CULTURE_NUMERIQUE: 'Culture et numérique',
  AUTRE: 'Autre',
};
