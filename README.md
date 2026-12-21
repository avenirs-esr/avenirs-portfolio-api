# avenirs-portfolio-api

## 🚀 Prérequis

- **Java** 25
- **Maven** 3.9 (versions de Java et Maven dans `.sdkmanrc`)
- **Docker**, pour la plateforme locale [srv-dev](https://github.com/avenirs-esr/srv-dev) (PostgreSQL et autres services)

---

## 🏗️ Installation

Clone le projet :

```bash
git clone https://github.com/avenirs-esr/avenirs-portfolio-api.git
cd avenirs-portfolio-api
```

### 📦 Accès à `avenirs-portfolio-common` (GitHub Packages)

`avenirs-portfolio-common` est une dépendance Maven publiée sur GitHub Packages, qui exige un jeton
même en lecture. Une seule fois par poste :

1. Créer un jeton GitHub (classic) avec le seul droit `read:packages`.
2. Le déclarer dans `~/.m2/settings.xml`, sous l'identifiant `github` :

```xml
<settings>
  <servers>
    <server>
      <id>github</id>
      <username>VOTRE_LOGIN_GITHUB</username>
      <password>VOTRE_JETON</password>
    </server>
  </servers>
</settings>
```

Par défaut, le build prend la dernière release de common. Pour tester une branche de common,
publiée en `<branche>-SNAPSHOT` par sa CI : `./mvnw verify -Davenirs-common.version=<branche>-SNAPSHOT`.
Pour construire l'image en local : `docker build --secret id=maven_settings,src=$HOME/.m2/settings.xml .`

---

## 🛠️ Lancer l’application

### 🐳 Dans la plateforme locale (srv-dev)

La plateforme complète (passerelle, CAS, base de données, autres services) tourne avec
[srv-dev](https://github.com/avenirs-esr/srv-dev) : voir son README pour l’installation. L’api y tourne
depuis son image `ghcr.io/avenirs-esr/avenirs-portfolio-api`, au tag choisi dans le `.env` de srv-dev
(`AVENIRS_PORTFOLIO_API_IMAGE_TAG`, `develop` par défaut).

Pour tester ses modifications dans la plateforme, construire l’image avec le tag `local`, puis la
sélectionner dans srv-dev :

```bash
# dans ce dépôt
docker build --secret id=maven_settings,src=$HOME/.m2/settings.xml -t ghcr.io/avenirs-esr/avenirs-portfolio-api:local .
# dans srv-dev, après AVENIRS_PORTFOLIO_API_IMAGE_TAG=local dans .env
docker compose up -d avenirs-portfolio-api
```

### 🚀 Mode développement

L’api peut aussi tourner hors conteneur, contre la base PostgreSQL de srv-dev (publiée sur le port
`65432`, base `avenirs_api`, rôle `avenirs_api_admin`). Le mot de passe est lu dans la variable
`DB_PASSWORD` : c’est la valeur de `SEC_AVENIRS_PORTFOLIO_API_DB_PASSWORD` du `.secrets.env` de srv-dev.

```bash
DB_PASSWORD=… mvn spring-boot:run
```

L’API sera accessible sur : [http://localhost:10000](http://localhost:10000). Des réglages locaux peuvent
aussi être mis dans `src/main/resources/env.properties` (ignoré par git).

---

## 📦 Base de données et changelogs Liquibase

### ✅ Appliquer les changelogs

Dans la plateforme, l’api applique elle-même ses changelogs Liquibase **à son démarrage**
(`SPRING_LIQUIBASE_ENABLED=true` dans srv-dev) : un nouveau changelog s’applique en redémarrant le
service. Il n’y a plus de commande à lancer.

Pour repartir d’une base vide (supprimée, recréée, puis remplie par l’api à son démarrage), depuis le
dossier `srv-dev` :

```bash
docker compose exec postgresql-primary /docker-entrypoint-initdb.d/10-avenirs-databases.sh drop api
docker compose exec postgresql-primary /docker-entrypoint-initdb.d/10-avenirs-databases.sh create api
docker compose restart avenirs-portfolio-api
```

---

### 🛠️ Générer un nouveau changelog

Depuis ce dépôt, avec la plateforme srv-dev démarrée (la base de référence est celle de srv-dev, la
configuration est dans `src/main/resources/liquibase.properties`) :

```bash
mvn liquibase:diff -Dliquibase.password=…   # SEC_AVENIRS_PORTFOLIO_API_DB_PASSWORD de srv-dev
```

Un fichier sera généré dans :
`src/main/resources/db/changelog/generated/`

**⚠️ Attention** :

- Même si aucun changement n’est détecté, **un fichier vide est quand même généré** → pense à le **supprimer
  manuellement**
- Liquibase ne détecte **pas tous les changements** (nullable, renommages, contraintes, etc.)
  → Toujours **relire le changelog généré** et corriger manuellement si besoin.

---

## 🧪 Lancer les tests

```bash
 mvn clean compile javadoc:javadoc verify
```

Les tests unitaires, d’intégration et les rapports de couverture sont générés.

---

## 🌱 Remplir la base avec des données de test

Au démarrage, si la base est vide, l’api y charge son **jeu de données de démo** : des données
fictives, un fichier CSV par table, dans `src/main/resources/dataset`. Une base qui contient déjà des
données n’est jamais modifiée.

- Dans srv-dev, c’est actif par défaut (`AVENIRS_PORTFOLIO_SEEDER_ENABLED`, à `false` dans le `.env`
  des serveurs de qualif et de recette).
- Pour revenir aux données initiales : `POST /admin/seeding/run`, avec l’en-tête `X-ADMIN-TOKEN`.

Pour faire évoluer ces données (Docker requis) :

```bash
./scripts/dataset.sh check     # vérifie que les fichiers suivent les changelogs (fait par la CI)
./scripts/dataset.sh refresh   # à lancer après l’ajout d’un changelog
./scripts/dataset.sh export    # remplace les fichiers par le contenu de la base locale
```

⚠️ Ne jamais exporter la base d’un serveur : uniquement des données fictives. Le détail du format est
dans le [README de common](https://github.com/avenirs-esr/avenirs-portfolio-common#demo-dataset).

---

## 🧹 Code Formatting – Google Java Format (via Spotless)

This project enforces code formatting using [google-java-format](https://github.com/google/google-java-format) via
the [Spotless Maven plugin](https://github.com/diffplug/spotless).

---

### ✅ Check code formatting

Before committing or pushing code, you can verify that your Java files follow the required format:

```bash
mvn spotless:check
```

### ✨ Format code

If you find any files that are not formatted correctly, you can automatically format them using:

```bash
mvn spotless:apply
```

---

## 📚 Documentation API

L’API est documentée via **Swagger** :

👉 [http://localhost:10000/avenirs-portfolio-api/swagger-ui](http://localhost:10000/avenirs-portfolio-api/swagger-ui) (en
local)

---

## 📈 Événements statistiques émis

Les événements partent vers le service statistics via le `StatisticEventPublisher` de
`avenirs-portfolio-common`, après le commit de la transaction et sans jamais bloquer le parcours.
L'établissement et la formation de l'acteur sont lus dans le back-office par le common, dans le
thread d'envoi (`GET /back-office/access/{eppn}/statistic-scope`), et envoyés en metadata quand ils
sont uniques.

| Événement              | Déclencheur                                                  | Objet                    |
|------------------------|--------------------------------------------------------------|--------------------------|
| `ACTIVITY_PUBLISHED`   | Première publication d'une activité principale               | `ACTIVITY` / activité    |
| `TRACE_CREATED`        | Création d'une trace par l'étudiant connecté                 | `TRACE` / trace          |
| `SKILL_ADDED`          | Ajout d'une compétence                                       | `SKILL` / compétence     |
| `FEEDBACK_REQUESTED`   | Nouvelle demande de feedback (pas la mise à jour d'une `NEW`) | `FEEDBACK` / feedback    |
| `FEEDBACK_SUBMITTED`   | Envoi d'un feedback par le staff                             | `FEEDBACK` / feedback    |
| `ASSESSMENT_SUBMITTED` | Premier envoi d'une évaluation (pas ses modifications)       | `DECLARED_ACTIVITY` / id |

Configuration : propriétés `avenirs.statistics.*` (voir le README de la lib common), désactivées
par `avenirs.statistics.enabled=false` dans le profil de test.

---

## 🔍 Surveillance et santé

Le projet inclut **Spring Boot Actuator**. Pour accéder aux endpoints:

👉 [http://localhost:10000/actuator](http://localhost:10000/actuator)

---

## ⚡ CI/CD et sécurité

Le projet inclut:

✅ Lint automatique  
✅ Couverture de tests et rapports  
✅ Analyse de sécurité (Trivy)  
✅ Publication automatique des rapports sur **GitHub Pages**
