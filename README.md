# Comparateur de programmes — présidentielle 2027

Comparaison sourcée des programmes des candidats, assistée par IA.

## Structure

```
comparateur-programmes/
├── backend/    Spring Boot 4.2 + Spring AI 2.1 (Java 21) : API REST sur :8080
└── frontend/   Angular 22 : interface sur :4200, proxy /api → :8080
```

## Prérequis

- Java 21, Maven 3.9+
- Node 22+, npm

## Lancer en local

Terminal 1, backend :

```bash
cd backend
mvn spring-boot:run
```

Vérif : http://localhost:8080/api/ping et http://localhost:8080/api/candidats

Terminal 2, frontend :

```bash
cd frontend
npm install
npm start
```

Ouvrir http://localhost:4200. Le bandeau vert « Le backend répond » confirme la communication front ↔ back.

## Comment le front parle au back

Le front appelle des URLs relatives (`/api/...`). En dev, `frontend/proxy.conf.json`
les redirige vers `http://localhost:8080`, donc pas besoin de CORS : le navigateur
ne voit qu'une seule origine. En prod, le même principe s'applique derrière un
reverse proxy (nginx) ou en servant le build Angular depuis Spring.

## Endpoints

| Méthode | URL                    | Description                      |
|---------|------------------------|----------------------------------|
| GET     | `/api/ping`            | Test de connexion                |
| GET     | `/api/candidats`       | Liste des candidats (fictifs)    |
| GET     | `/api/candidats/{id}`  | Un candidat, 404 si inconnu      |
| GET     | `/actuator/health`     | Santé de l'application           |

## Tests

```bash
cd backend && mvn test
cd frontend && npx ng test --watch=false
```

## Prochaines étapes

1. PostgreSQL + pgvector (docker-compose) à la place des données en mémoire
2. Modèle de données : Candidat, Source (URL, date, hash), Mesure (thème, texte, citation)
3. Spring AI : extraction structurée des mesures depuis un document source
4. Vérification automatique que chaque citation existe dans la source
