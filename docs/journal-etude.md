# Journal d'étude — Comparateur de programmes 2027

> **À quoi sert ce fichier.** C'est la mémoire du projet, pour écrire à la fin une série de posts LinkedIn :
> (1) faire connaître le site, (2) surtout, raconter la réflexion sur le choix des modèles et l'amélioration
> de l'analyse des programmes.
>
> **Règles de mise à jour (pour Claude et Alan).**
> - Ajouter une entrée à chaque décision, expérience ou découverte qui pèse sur le projet. Rien d'autre.
> - Une entrée = le contexte en une ligne, ce qu'on a fait, **les chiffres**, **ce qu'on en retient**.
> - Garder les surprises et les erreurs : ce sont les meilleurs posts.
> - Ne jamais réécrire une entrée passée : ajouter une nouvelle entrée qui la corrige.
> - Mettre à jour « Chiffres clés » et « Angles de posts » quand une entrée les change.

---

## Le projet en 5 lignes

- Site qui récupère les programmes des candidats à la présidentielle 2027 et les compare avec l'IA.
- Projet portfolio d'Alan (développeur Java/Spring, en reconversion vers l'AI engineering).
- Principe non négociable : **neutralité et sourçage**. Aucune mesure affichée sans sa citation exacte et vérifiable.
- Stack : Spring Boot 4.2 + Spring AI 2.1, Angular 22, monorepo.
- Contexte : au 15/11/2026, 5 programmes publiés, 10 candidats avec de premières propositions, 13 sans programme.

## Chiffres clés (à jour au 21/11/2026)

- Coût cumulé des appels LLM : **≈ 0,03 $** (5 essais).
- 4 modèles comparés, 2 fournisseurs.
- 25 tests automatisés côté backend, aucun n'appelle un vrai LLM.

## Angles de posts envisagés

1. **Pourquoi ce projet**, et pourquoi la neutralité impose des choix techniques (pas de note ni de jugement par l'IA).
2. **« Comment j'empêche un LLM d'inventer des citations »** : un vérificateur sans IA qui contrôle chaque citation contre la source.
3. **« L'IA a attribué 1,2 milliard à la mauvaise mesure »** : la citation était exacte, le montant non. Pourquoi vérifier les citations ne suffit pas.
4. **« 4 modèles, 2,5 centimes »** : méthode du banc d'essai, mesurer plutôt que choisir sur le papier.
5. **Les pièges des comparatifs** : les tokens ne se comparent pas entre fournisseurs, un texte trop facile ne départage personne.
6. **Développer avec un petit budget** : simulation avant chaque lancement, plafonds, recharge automatique coupée.

---

## Décisions

### D1 — 21/11/2026 — Pas de jugement de valeur par le LLM
- « Progrès social » est un critère orienté : la même mesure est un progrès ou un recul selon le bord politique.
- **Décision** : comparer sur des axes descriptifs (ce que la mesure change, pour qui). Aucune note générée.
- Budgets : on extrait et compare les chiffrages **annoncés** par les candidats. Le LLM n'estime jamais un coût lui-même.

### D2 — 21/11/2026 — Dé-risquer l'IA avant tout le reste
- Le vrai risque du projet : un LLM sait-il extraire des mesures fiables et sourcées d'un programme ?
- **Décision** : construire d'abord un banc d'essai d'extraction, avant la base de données, le scraping et le front.

### D3 — 21/11/2026 — Choisir le modèle en le mesurant
- Plutôt que de choisir sur les fiches techniques, banc d'essai **2 fournisseurs × 2 gammes** :
  Claude Sonnet 5.5 et GPT-6.2 Sol (2 $ / 10 $ par million de tokens), Claude Haiku 5.5 et GPT-6 Luna (0,10 $ / 0,50 $).
- Métriques : taux de citations vérifiées, taux de chiffrages vérifiés, nombre de mesures, stabilité entre répétitions, coût, durée.
- Même prompt pour tous les modèles et tous les candidats : condition de la neutralité.

### D4 — 21/11/2026 — Garde-fous budgétaires
- Mode simulation qui estime le coût maximum sans appeler aucun modèle, à lancer avant chaque banc.
- Plafond de 32 000 tokens de sortie par appel, une seule relance en cas d'échec, recharge automatique des crédits désactivée.
- Suivi du coût intégré au rapport du banc d'essai plutôt qu'un tableau de bord dédié (éviter de construire un deuxième produit).

---

## Expériences

### E1 — 21/11/2026 — Haiku sur un programme fictif (9 mesures, 2 chiffrages)
- **Résultat** : 9/9 mesures trouvées, 9/9 citations vérifiées, slogans ignorés, résumés neutres. Coût 0,0007 $.
- **Mais** : le coût de 1,2 milliard des heures supplémentaires était aussi attribué à la hausse du salaire minimum.
- **Leçon** : une citation exacte ne garantit pas que les données qui l'accompagnent le sont.
- **Action** : un chiffrage n'est validé que s'il figure dans la citation vérifiée de **sa propre** mesure. Prompt précisé.

### E2 — 21/11/2026 — Haiku, après la correction
- **Résultat** : l'erreur d'attribution a disparu. Mais 2/9 chiffrages vérifiés seulement.
- **Cause** : pour les mesures sans montant, Haiku a écrit le **texte** `"null"` au lieu d'une valeur vide.
- **Leçon** : « sortie structurée » ne veut pas dire « données propres ». Il faut nettoyer côté code, sans compter sur le modèle.
- **Action** : normalisation (`"null"`, `"aucun"`, `"n/a"`… deviennent une absence). Résultat ensuite : 9/9 et 2/2, pour 0,0012 $.

### E3 — 21/11/2026 — Les 4 modèles sur le programme fictif
- **Résultat** : les 4 obtiennent 9/9 mesures et 9/9 citations vérifiées. Coût total 0,025 $.
  Sonnet 0,0144 $ (6,1 s) · GPT Sol 0,0092 $ (11,2 s) · Haiku 0,0011 $ (6,8 s) · GPT Luna 0,0004 $ (5,8 s).
- **Surprise 1** : GPT Sol a mis « 5 % » comme chiffrage du salaire minimum, et la vérification l'a validé (le chiffre est bien dans la citation).
  **Leçon** : le vérificateur contrôle *d'où vient* un chiffre, pas *ce qu'il représente*.
- **Surprise 2** : pour le même texte, OpenAI compte 740 tokens d'entrée et Anthropic 1 588.
  **Leçon** : on ne compare jamais des tokens entre fournisseurs, seulement des coûts en dollars.
- **Limite** : le texte fictif est trop facile, il ne départage pas les modèles. Il faut de vrais programmes.
- **Action proposée** (en attente) : prompt limitant le chiffrage au coût ou au financement en euros, et garde-fou qui exige une somme d'argent.

---

## Questions ouvertes

- Les modèles économiques tiennent-ils sur un vrai programme long (50 000 à 150 000 tokens) ?
- Les résultats sont-ils stables d'une répétition à l'autre ?
- Faut-il découper les programmes trop longs, et comment garder des citations fiables dans ce cas ?
