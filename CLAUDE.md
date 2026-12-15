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
backend/    Spring Boot 4.2, Spring AI 2.1 (BOM), JPA + Flyway, Java 21, Maven — API REST sur :8080
donnees/    sources.yml (registre versionné) ; programmes/ et rapports/ non versionnés
docker-compose.yml  PostgreSQL 17 + pgvector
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
- Extraction et banc d'essai :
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
- **Base de données** : PostgreSQL 17 + pgvector (`docker compose up -d` à la racine), schéma par migrations Flyway
  (`backend/src/main/resources/db/migration`, Hibernate en `validate`). Tables : candidat → source → version_source
  (texte + empreinte SHA-256) → extraction (modèle, version du prompt, coût) → mesure. Candidats lus en base.
- **Registre des sources** : `donnees/sources.yml` (versionné, validé par un humain, URL officielle obligatoire).
  `POST /api/collecte/import-banc-essai` {dossier, fichier, modele, repetition, versionPrompt?} importe une extraction
  déjà payée (vérifications refaites, idempotent). Les rapports enregistrent désormais `versionPrompt`
  (`InstructionsExtraction.VERSION`, à incrémenter à chaque modification du prompt).
- **Collecteur** (`collecte.service.CollecteService`) : `POST /api/collecte[?candidat=slug][&extraire=true]`
  télécharge chaque URL du registre (robots.txt respecté, User-Agent identifié, pause entre requêtes), convertit
  (PDF : PDFBox, HTML : jsoup), nettoie (`NettoyeurTexte` : en-têtes, pieds, numéros de page, mots coupés ; jamais
  une ligne avec une somme d'argent ; lignes retirées rendues dans le bilan) et n'enregistre une version que si
  l'empreinte du texte change. Original gardé (`version_source.contenu_original`), chaque passage journalisé
  (table `collecte`, migration V2). `extraire=true` lance le modèle par défaut une seule fois par texte/modèle/prompt.
  Plan B : `fichier-local` du registre si le site bloque. Requêtes : `backend/http/collecte.http`.
  `suivre-liens: true` : la page du registre est un sommaire ; ses liens situés sous la même adresse (un niveau,
  max `max-pages-par-sommaire`) deviennent des sources filles (`source.parent_id`, migration V3), chacune avec
  son empreinte et son extraction ; le texte du sommaire = la liste de ses liens (jamais extrait).
  Validation réelle : 57/57 citations GPT Sol retrouvées dans le texte converti automatiquement (PDF LFI).
- Règle éditoriale du registre : pour chaque candidat, seulement les programmes et budgets les plus récents.
- Tests base de données : Testcontainers (`support/BaseDeDonneesDeTest`) si Docker est disponible, sinon la base locale.
- Guide pédagogique RAG / vecteurs : `docs/apprendre-rag.md` (une section par étape).
- Textes réels de programmes : à déposer dans `donnees/programmes/*.txt` (non versionnés, sauf l'exemple fictif).
- Clés API : variables d'environnement `ANTHROPIC_API_KEY`, `OPENAI_API_KEY`.
- Tests : 58 backend (doublures partagées dans `support/DonneesDeTest`), 4 frontend.

## Plan
1. Extraction par LLM + banc d'essai (fait ; modèles retenus : gpt-sol en prod, gpt-luna en dev).
2. Vérification automatique des citations et des chiffrages (fait).
3. PostgreSQL + pgvector, schéma relationnel, registre des sources, import des extractions (fait le 30/11/2026).
4. Collecteur : téléchargement poli, conversion, nettoyage mesuré, détection des changements, extraction sur demande
   (fait le 07/12/2026). Reste : planification automatique (collecte périodique) quand le registre sera complet.
5. **[PROCHAINE ÉTAPE]** RAG (modèles d'embedding par API uniquement, pas de modèle local ; mini-banc sur ~30 paires
   étiquetées pour régler le seuil de distance et le contenu vectorisé, et confirmer le modèle) : embeddings des mesures vérifiées (pgvector), rapprochement entre candidats, recherche en langage naturel,
   résultats équilibrés par candidat. Documenter chaque concept dans `docs/apprendre-rag.md`.
6. Front de comparaison : grille candidats × thèmes, chaque mesure liée à sa citation.
7. Afficher les graphiques et schémas originaux des programmes à côté des mesures (sans interprétation par l'IA).
8. Aide à la découverte de sources : l'IA propose, un humain valide.

## Commandes
```bash
docker compose up -d                   # base PostgreSQL + pgvector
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
