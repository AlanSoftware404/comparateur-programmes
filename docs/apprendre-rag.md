# Apprendre le RAG et les bases vectorielles — en construisant le comparateur

Ce guide suit l'implémentation, étape par étape. Chaque section explique un concept, puis montre où il vit
dans le code. Il grandit avec le projet.

---

## Étape 1 — La base de données : relationnel d'abord, vecteurs ensuite

### Pourquoi deux façons de stocker

| Besoin | Outil | Exemple dans le projet |
|---|---|---|
| Retrouver une donnée **exacte** et ses liens | Base **relationnelle** (tables, clés, jointures) | « les mesures de ce candidat, issues de telle version de tel PDF » |
| Retrouver ce qui est **proche par le sens** | **Vecteurs** + recherche par similarité | « les mesures qui parlent de l'âge de départ à la retraite », même sans le mot « retraite » |

Le site affiche des faits sourcés : le relationnel est la base. Les vecteurs viennent **en plus**, pour rapprocher
et rechercher. **pgvector** permet d'avoir les deux dans un seul PostgreSQL : une mesure, sa source et son vecteur
sont dans la même base, reliés par des clés, interrogeables dans une même requête.

> Une base vectorielle dédiée (Qdrant, Pinecone…) se justifie à partir de millions de vecteurs ou de besoins
> spécifiques. Ici, quelques milliers de mesures : PostgreSQL + pgvector suffit largement.

### Le schéma (`backend/src/main/resources/db/migration/V1__schema_initial.sql`)

```
candidat ──< source ──< version_source ──< extraction ──< mesure
            (URL officielle)  (texte + empreinte)  (modèle, prompt, coût)  (citation vérifiée…)
```

- **`source`** : un document officiel suivi, validé par un humain (registre `donnees/sources.yml`).
- **`version_source`** : le texte de ce document **à un instant donné**, avec son **empreinte SHA-256**.
  Même texte = même empreinte : on ne stocke jamais deux fois le même texte, et l'on sait immédiatement
  si un document a changé.
- **`extraction`** : un passage d'un modèle sur une version, avec le **modèle**, la **version du prompt** et le **coût**.
  C'est la traçabilité : on peut toujours dire *qui* a produit une mesure, *avec quelles instructions*.
- **`mesure`** : ce qui est affiché, avec le résultat des vérifications faites par le code.

### Les migrations Flyway

Le schéma n'est jamais créé « à la main » ni par Hibernate (`ddl-auto: validate` : Hibernate vérifie seulement
que les entités Java correspondent aux tables). Chaque évolution est un fichier SQL numéroté (`V1__…`, `V2__…`),
appliqué une seule fois, dans l'ordre, et enregistré dans la table `flyway_schema_history`.
Avantage : n'importe quelle base (la tienne, celle des tests, la production) arrive exactement au même schéma.

### Idempotence : ne jamais payer deux fois

`collecte.service.ImportBancEssaiService` importe une extraction déjà payée lors d'un banc d'essai.
Réimporter la même chose ne crée rien : la combinaison *(version du texte, modèle, version du prompt)* est
unique. Le même principe servira au collecteur : l'extraction (payante) n'est relancée que si l'empreinte
du texte change.

### Où regarder dans le code

| Concept | Fichier |
|---|---|
| Schéma | `db/migration/V1__schema_initial.sql` |
| Entités JPA (une classe = une table) | `*/persistance/*Entite.java` |
| Requêtes générées depuis le nom de la méthode | `*/persistance/*Repository.java` (ex. `findBySourceIdAndEmpreinte`) |
| Empreinte SHA-256 | `collecte/service/Empreintes.java` |
| Import idempotent | `collecte/service/ImportBancEssaiService.java` |
| Base de test (Testcontainers ou base locale) | `src/test/java/.../support/BaseDeDonneesDeTest.java` |

---

## Étape 2 — L'ingestion : faire entrer les documents officiels

### Où on en est dans un système RAG

Un système RAG (*Retrieval-Augmented Generation*) a deux moitiés :

```
INGESTION (hors ligne, une fois par document)          INTERROGATION (à chaque question)
collecter → convertir → nettoyer → découper → vectoriser    question → vecteur → recherche → réponse sourcée
└──────────── étape 2 ────────────┘ └── étape 3 ──┘
```

La qualité de tout ce qui suit dépend de l'ingestion : un texte mal converti donne des citations introuvables,
des vecteurs bruités et des réponses fausses. On dit souvent *garbage in, garbage out*.

### Le collecteur (`collecte/service/CollecteService.java`)

Pour chaque source du registre `donnees/sources.yml` :

1. **Télécharger** l'URL officielle, en robot poli (`AccesWebPoli`) : il s'identifie (`User-Agent` avec un lien
   vers le projet), lit et respecte le **robots.txt** du site (`RobotsTxt`), et fait une pause entre deux requêtes
   vers le même site.
2. **Convertir** en texte, sans IA (`ConvertisseurDocument`) : PDFBox lit la couche texte des PDF, page par page ;
   jsoup garde le contenu d'une page web sans les menus, scripts et pieds de page. Garde-fou : si le registre
   annonce un PDF et que le site renvoie une page HTML (erreur, connexion requise), on refuse.
3. **Nettoyer** (`NettoyeurTexte`) : en-têtes, pieds et numéros de page retirés, mots coupés recollés.
   Une ligne contenant une somme d'argent n'est jamais retirée, et la liste des lignes retirées est rendue.
4. **Comparer l'empreinte** SHA-256 du texte à celles déjà connues : même texte, rien à faire ; texte nouveau,
   nouvelle version. L'extraction (payante) n'est lancée que sur demande, une seule fois par texte, modèle et prompt.

**Programme publié en pages web.** Une source marquée `suivre-liens: true` est un sommaire : le collecteur suit
ses liens situés sous la même adresse (`ExtracteurLiens`) et traite chaque page comme une source distincte.
Pour un futur RAG, c'est aussi un premier découpage naturel du document (par chapitre), qui garde à chaque
morceau son adresse d'origine.

Le fichier original (le PDF tel que téléchargé) est gardé en base, dans `version_source.contenu_original` :
si le site le modifie ou le supprime, on peut toujours montrer ce qui a été lu. Chaque passage est journalisé
dans la table `collecte`, même quand rien n'a changé.

### Pourquoi l'empreinte porte sur le texte, pas sur le fichier

Un PDF peut être régénéré (nouvelle date dans ses métadonnées, autre compression) sans qu'un seul mot change.
Une empreinte sur le fichier déclencherait une nouvelle extraction payante pour rien. L'empreinte sur le texte
nettoyé ne change que si le contenu change. Revers : une nouvelle règle de nettoyage change le texte de tous
les documents, donc leurs empreintes. Le nettoyage doit être stable.

### Mesurer la qualité de la conversion

Pas de « ça a l'air bien » : on rejoue les citations déjà vérifiées d'une extraction réelle contre le texte
produit automatiquement. Une citation introuvable désigne un défaut de conversion précis (voir le journal d'étude,
7/12/2026). C'est le même principe que le banc d'essai : une métrique, puis des corrections ciblées.

### Où regarder dans le code

| Concept | Fichier |
|---|---|
| Orchestration de la collecte | `collecte/service/CollecteService.java` |
| robots.txt (RFC 9309) | `collecte/service/RobotsTxt.java` |
| Accès réseau isolé derrière une interface (doublure dans les tests) | `collecte/client/ClientHttp.java` |
| PDF / HTML → texte | `collecte/service/ConvertisseurDocument.java` |
| Suivi d'un sommaire (un chapitre = une source) | `collecte/service/ExtracteurLiens.java`, migration V3 |
| Nettoyage et ses garde-fous | `collecte/service/NettoyeurTexte.java` |
| Original et journal en base | `db/migration/V2__collecte.sql` |

---

## Étapes suivantes (à venir)

3. **Les embeddings** : transformer une mesure en vecteur de nombres ; ce que « proche » veut dire (similarité cosinus).
4. **La recherche par similarité** avec pgvector : index, requêtes, pièges.
5. **Le RAG** : retrouver les mesures pertinentes puis les présenter (ou les faire résumer) en gardant les citations,
   et en restant équitable entre candidats.
