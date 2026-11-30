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

## Étapes suivantes (à venir)

2. **Les embeddings** : transformer une mesure en vecteur de nombres ; ce que « proche » veut dire (similarité cosinus).
3. **La recherche par similarité** avec pgvector : index, requêtes, pièges.
4. **Le RAG** : retrouver les mesures pertinentes puis les présenter (ou les faire résumer) en gardant les citations,
   et en restant équitable entre candidats.
