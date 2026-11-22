# CLAUDE.md — Comparateur de programmes présidentiels 2027

## Objectif
Site qui récupère les programmes des candidats à la présidentielle 2027 et les compare
avec l'IA (budget, mesures sociales, etc.). Projet portfolio d'Alan, orienté AI engineering,
mené en parallèle d'un autre projet.

## Principes non négociables
- **Neutralité** : même pipeline, même prompt, même traitement pour tous les candidats.
  Comparer sur des axes descriptifs (« augmente / réduit X », public concerné), jamais
  de note ou de jugement de valeur généré par le LLM (« progrès social » est orienté).
- **Sourçage** : aucune mesure affichée sans citation exacte et lien vers la source.
- **Anti-hallucination** : chaque citation extraite par le LLM est vérifiée par du code
  (string matching / similarité) contre le texte source ; sinon rejet ou signalement.
- **Budgets** : extraire et comparer les chiffrages *annoncés* par les candidats,
  signaler les absences. Ne jamais produire d'estimation budgétaire par le LLM.
- Données de test : candidats fictifs (« Candidat A », « Parti fictif 1 »), pas de vrais noms.

## Contexte
Fin 2026, la plupart des candidats n'ont pas encore publié de programme complet :
le système doit gérer programmes partiels, déclarations éparses et mises à jour fréquentes.

## Architecture (monorepo)
```
backend/    Spring Boot 4.2, Spring AI 2.1 (BOM), Java 21, Maven — API REST sur :8080
frontend/   Angular 22 (standalone, signals) — :4200, proxy /api → :8080 (proxy.conf.json)
.run/       Configurations de lancement IntelliJ (Backend, Frontend, Back + Front)
```
- Le front appelle des URLs relatives `/api/...` ; pas de CORS en dev grâce au proxy.
- Livraison prévue : deux images Docker (back : jar ; front : nginx qui fait aussi le proxy /api)
  + docker-compose à la racine.
- Les interfaces TypeScript (`frontend/src/app/candidats/candidat.ts`) reflètent les records Java :
  les garder synchronisées dans le même commit.

## État actuel
- Endpoints : `GET /api/ping`, `GET /api/candidats[/{id}]`, `/actuator/health`
- Étape 1 codée (branche `etape-1-extraction`) :
  - `POST /api/extraction` {texte, modele} → mesures + `citationVerifiee` + `statutChiffrage`
    (AUCUN / VERIFIE / NON_VERIFIE : un chiffrage n'est vérifié que s'il figure dans la citation vérifiée
    de sa propre mesure) + métriques (tokens, coût $, durée)
  - `GET /api/extraction/modeles`, `GET /api/banc-essai/fichiers`
  - `POST /api/banc-essai` {fichiers?, modeles?, repetitions?, simulation?} → rapport Markdown + JSON
    dans `donnees/rapports/` (non versionné). Toujours lancer d'abord avec `"simulation": true`.
  - Requêtes prêtes : `backend/http/banc-essai.http`
  - `GET /api/banc-essai/rapports` et `GET /api/banc-essai/rapports/{dossier}/comparaison?fichier=&repetition=` :
    mesures de chaque modèle regroupées par passage du programme (citations qui se chevauchent) + couverture
    par modèle (`bancessai.service.ComparaisonService`). Page de test : http://localhost:4200/banc-essai
  - Clients LLM : délai 5 min et 1 relance max (application.yml) ; la cause racine des échecs est dans le rapport.
- **Modèles retenus (banc d'essai du 22/11/2026)** : `comparateur.llm.modele-par-defaut` = `gpt-luna` en développement,
  `gpt-sol` avec le profil `prod` (`application-prod.yml`, lancer avec `--spring.profiles.active=prod`).
  `POST /api/extraction` sans `modele` utilise ce modèle par défaut. Prompt d'extraction : v4.
- Packages backend : par fonctionnalité (`candidat`, `extraction`, `llm`, `bancessai`, `commun`), puis par couche
  (`api`, `service`, `domaine`, `client`, `config`). Exceptions métier héritant de `RequeteInvalideException`,
  traduites en 400 par l'unique `commun.erreur.GestionnaireErreurs`. Modèles LLM via `llm.service.CatalogueModeles`,
  prompt dans `extraction.service.InstructionsExtraction`, fichiers du banc via `bancessai.client.StockageBancEssai`.
- Frontend : routage (`app.routes.ts`), `core/` (ping, statut du backend), `features/candidats/` et
  `features/banc-essai/` (`data`, `pages`, `components`).
- Textes réels de programmes : à déposer dans `donnees/programmes/*.txt` (non versionnés, sauf l'exemple fictif).
- Clés API : variables d'environnement `ANTHROPIC_API_KEY`, `OPENAI_API_KEY`.
- Tests : 34 backend (doublures partagées dans `support/DonneesDeTest`), 4 frontend.

## Plan
1. **[CODÉE, banc d'essai à lancer] Spike Spring AI** : `POST /api/extraction` reçoit le texte brut d'un
   programme et renvoie une liste de `Mesure` (thème, résumé, citation exacte, chiffrage annoncé
   ou null) via la sortie structurée de Spring AI vers des records Java. En mémoire, pas de BDD.
   But : juger la qualité d'extraction sur 2-3 vrais textes. Fournisseur LLM pas encore choisi
   (comparaison Anthropic vs OpenAI, voir banc d'essai ci-dessous). Clé API via variable d'environnement, jamais commitée.
   Spring AI 2.1 (BOM importé dans le pom) ; utiliser la sortie structurée native (.useProviderStructuredOutput()).
   Banc d'essai prévu : Claude Sonnet 5.5 et GPT-6.2 Sol (haut de gamme), Claude Haiku 5.5 et GPT-6 Luna (économiques).
2. Vérification automatique des citations et des chiffrages contre la source (faite).
   Premier essai réel : Haiku sur le texte fictif, 9/9 citations vérifiées, mais un coût attribué à la mauvaise
   mesure, d'où la vérification des chiffrages.
3. PostgreSQL (docker-compose) + entités `Candidat`, `Source` (URL, date, hash), `Mesure`.
4. Front de comparaison : grille candidats × thèmes, chaque mesure liée à sa citation.
5. pgvector pour rapprocher les mesures similaires entre candidats + synthèse neutre.
6. Afficher à côté des mesures les graphiques et schémas originaux des programmes (capture de page + lien),
   sans interprétation par l'IA. Lecture des graphiques par un modèle : éventuelle seconde étude, plus tard.
7. Ingestion automatisée (PDF / pages web, détection de changements par hash).

## Commandes
```bash
cd backend && mvn spring-boot:run      # back
cd backend && mvn test
cd frontend && npm start               # front
cd frontend && npx ng test --watch=false
```

## Journal d'étude (obligatoire)
- `docs/journal-etude.md` retrace les décisions, expériences et découvertes du projet, pour rédiger
  des posts LinkedIn à la fin. À chaque décision, expérience ou découverte qui compte, ajouter une entrée
  en suivant les règles en tête du fichier : le raisonnement (options, critère, compromis, leçon), les évolutions du prompt et leur raison. Pas de détail inutile ni de chiffres sur les textes fictifs.

## Conventions
- Architecture : suivre le skill `architecture-spring-angular` (couches, SOLID pragmatique, checklist avant commit).
- Code et noms métier en français (Candidat, Mesure, Source), commentaires en français.
- Records Java pour les DTO, injection par constructeur.
- Environnement de dev : Windows, IntelliJ, PowerShell.
