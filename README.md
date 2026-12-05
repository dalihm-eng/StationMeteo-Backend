# StationMeteo-Backend — Projet Fil Rouge (Station Météo Connectée)

## 1. Présentation du projet

**StationMeteo-Backend** est une plateforme web de supervision environnementale IoT développée avec **Spring Boot 3.5.16** et **Java 17 LTS**. Elle centralise la gestion d'un parc de capteurs météorologiques répartis sur différents emplacements physiques, ingère leurs télémesures de température et d'humidité via le protocole **MQTT**, enregistre durablement l'historique dans **PostgreSQL**, et restitue les données en temps réel sur un tableau de bord interactif (**WebSocket STOMP + Chart.js**).

> **Note :** En phase de développement et de démonstration, les capteurs physiques sont simulés via le script Python `scripts/simulateur_meteo.py` ou l'outil `mosquitto_pub`.

---

## 2. Objectifs

- Administrer les emplacements et les capteurs connectés (CRUD complet avec validation Jakarta).
- Recevoir les flux asynchrones MQTT sur le topic `meteo/capteur/+/data` (QoS 1).
- Surveiller les trames JSON brutes en direct dans une console web dédiée.
- Persister automatiquement chaque mesure valide (pour un capteur existant et actif) dans PostgreSQL.
- Consulter, filtrer (par capteur et par période), trier et paginer l'historique des mesures.
- Visualiser l'évolution des températures et de l'humidité en temps réel (< 2 secondes) via WebSocket/STOMP et Chart.js.

---

## 3. Technologies utilisées

| Couche | Technologie / Outil | Version |
| :--- | :--- | :--- |
| Langage & Runtime | Java LTS | 17 |
| Framework Backend | Spring Boot (MVC, IoC, Validation, Data JPA, WebSocket) | 3.5.16 |
| Build & Dépendances | Apache Maven | 3.9.x |
| Moteur de vues & UI | Thymeleaf, HTML5, CSS3, Bootstrap, Bootstrap Icons | 5.3.3 |
| ORM & Base de données | Hibernate ORM / PostgreSQL | 6.6 / 19 (ou 15+) |
| Protocole IoT | Eclipse Mosquitto + Spring Integration MQTT + Paho | 2.1.x / 1.2.5 |
| Temps réel & Graphiques | Spring WebSocket (STOMP + SockJS) + Chart.js | 4.4.3 |
| Simulateur de capteurs | Python + `paho-mqtt` | 3.11+ / 2.x |
| Tests | JUnit 5, Spring Boot Test, MockMvc, H2 (profil `test`) | - |
| Gestion de versions | Git | 2.x |

---

## 4. Architecture

```text
Simulateur Python (paho-mqtt) / mosquitto_pub
        │  publish JSON (QoS 1) -> meteo/capteur/{id}/data
        ▼
Broker MQTT (Eclipse Mosquitto - localhost:1883)
        │  subscribe
        ▼
Spring Integration MQTT (MqttConfig + MqttSubscriber)
        │
        ▼
MqttMessageHandler (Validation JSON + Jakarta Validation)
   ├──► MqttService (Tampon Console Web /mqtt)
   ├──► MesureService ──► MesureRepository ──► PostgreSQL (base: stationmeteo)
   └──► SimpMessagingTemplate (/topic/mesures via WebSocket STOMP)
                                │
                                ▼  push < 2s
                        Dashboard Chart.js (/dashboard)
```

---

## 5. Structure des dossiers

```text
StationMeteo-Backend/
├── pom.xml
├── README.md
├── .gitignore
├── scripts/
│   ├── init_db.sql
│   └── simulateur_meteo.py
└── src/
    ├── main/
    │   ├── java/com/stationmeteo/
    │   │   ├── StationMeteoApplication.java
    │   │   ├── config/
    │   │   │   ├── AppConfig.java
    │   │   │   ├── MqttConfig.java
    │   │   │   └── WebSocketConfig.java
    │   │   ├── controller/
    │   │   │   ├── HomeController.java
    │   │   │   ├── EmplacementController.java
    │   │   │   ├── CapteurController.java
    │   │   │   ├── MqttConsoleController.java
    │   │   │   ├── MesureController.java
    │   │   │   └── DashboardController.java
    │   │   ├── dto/
    │   │   │   ├── MqttMeasurementDTO.java
    │   │   │   └── MesureRealtimeDTO.java
    │   │   ├── entity/
    │   │   │   ├── Emplacement.java
    │   │   │   ├── Capteur.java
    │   │   │   └── Mesure.java
    │   │   ├── exception/
    │   │   │   ├── BusinessRuleException.java
    │   │   │   ├── ResourceNotFoundException.java
    │   │   │   └── GlobalExceptionHandler.java
    │   │   ├── mqtt/
    │   │   │   ├── MqttSubscriber.java
    │   │   │   └── MqttMessageHandler.java
    │   │   ├── repository/
    │   │   │   ├── EmplacementRepository.java
    │   │   │   ├── CapteurRepository.java
    │   │   │   └── MesureRepository.java
    │   │   └── service/
    │   │       ├── StationOverviewService.java
    │   │       ├── EmplacementService.java
    │   │       ├── CapteurService.java
    │   │       ├── MqttService.java
    │   │       └── MesureService.java
    │   └── resources/
    │       ├── application.properties
    │       ├── application-local.properties.example
    │       ├── static/css/style.css
    │       ├── static/js/{app.js,dashboard.js}
    │       └── templates/
    │           ├── layout/base.html
    │           ├── fragments/{header,footer,sidebar}.html
    │           ├── home.html
    │           ├── capteurs/{liste,formulaire,detail}.html
    │           ├── emplacements/{liste,formulaire}.html
    │           ├── mqtt/console.html
    │           ├── mesures/historique.html
    │           ├── dashboard/dashboard.html
    │           └── error/error.html
    └── test/
        ├── java/com/stationmeteo/...
        └── resources/application-test.properties
```

---

## 6. Prérequis logiciels

- **Java JDK 17 LTS**
- **Apache Maven 3.9+**
- **PostgreSQL** (service actif sur le port `5432`)
- **Eclipse Mosquitto** (service actif sur le port `1883`)
- **Python 3.10+** avec le module `paho-mqtt`
- **Git**

---

## 7. Liens officiels de téléchargement

- **Java 17 LTS (Eclipse Temurin)** : https://adoptium.net/temurin/releases/?version=17&os=windows&arch=x64&package=jdk
- **Apache Maven** : https://maven.apache.org/download.cgi
- **PostgreSQL** : https://www.postgresql.org/download/windows/
- **Eclipse Mosquitto** : https://mosquitto.org/download/
- **Git** : https://git-scm.com/download/win
- **Python** : https://www.python.org/downloads/
- **Paho MQTT (Python)** : https://pypi.org/project/paho-mqtt/

---

## 8. Installation de Java

1. Télécharger l'archive ZIP ou l'installeur `.msi` d'**Eclipse Temurin JDK 17 LTS** (Windows x64).
2. Installer ou extraire vers `C:\Users\<utilisateur>\.jdks\temurin-17`.
3. Définir la variable d'environnement `JAVA_HOME` vers ce dossier et ajouter `%JAVA_HOME%\bin` au `PATH`.
4. Vérifier avec `java -version` et `javac -version`.

---

## 9. Installation de Maven

1. Télécharger `apache-maven-3.9.x-bin.zip` depuis le site officiel Apache Maven.
2. Extraire l'archive (ex. `C:\Users\<utilisateur>\AppData\Local\Programs\apache-maven-3.9.x`).
3. Définir `MAVEN_HOME` vers ce dossier et ajouter `%MAVEN_HOME%\bin` au `PATH`.
4. Vérifier avec `mvn -version` (doit afficher `Java version: 17.x`).

---

## 10. Installation de PostgreSQL

1. Installer PostgreSQL pour Windows en conservant le port par défaut `5432`.
2. Ajouter `C:\Program Files\PostgreSQL\<version>\bin` au `PATH`.
3. Vérifier que le service `postgresql-x64-<version>` est en état `Running`.

---

## 11. Installation de Mosquitto

1. Installer Eclipse Mosquitto dans `C:\Program Files\Mosquitto`.
2. Ajouter `C:\Program Files\Mosquitto` au `PATH`.
3. Vérifier que le service `mosquitto` est en état `Running` sur le port `1883`.

---

## 12. Configuration de la base de données

1. Exécuter le script SQL d'initialisation en tant qu'administrateur `postgres` :
   ```powershell
   psql -U postgres -f scripts/init_db.sql
   ```
2. Copier le modèle de configuration locale (ce fichier est ignoré par Git) :
   ```powershell
   Copy-Item src\main\resources\application-local.properties.example src\main\resources\application-local.properties
   ```
3. Vérifier les identifiants dans `src\main\resources\application-local.properties` :
   ```properties
   spring.datasource.url=jdbc:postgresql://localhost:5432/stationmeteo
   spring.datasource.username=stationmeteo
   spring.datasource.password=stationmeteo_pwd
   ```
   Hibernate génère et met à jour automatiquement les tables `emplacement`, `capteur` et `mesure` au démarrage (`spring.jpa.hibernate.ddl-auto=update`).

---

## 13. Configuration MQTT

Dans `src/main/resources/application.properties` :

```properties
mqtt.enabled=true
mqtt.broker-url=tcp://localhost:1883
mqtt.client-id=station-meteo-backend
mqtt.topic=meteo/capteur/+/data
mqtt.qos=1
```

Format JSON attendu sur le topic `meteo/capteur/<sensorId>/data` :

```json
{
  "sensorId": "C01",
  "temperature": 22.5,
  "humidity": 65
}
```

---

## 14. Lancement de l'application

```powershell
mvn spring-boot:run
```

Puis ouvrir dans un navigateur :
- Accueil : http://localhost:8080/
- Emplacements : http://localhost:8080/emplacements
- Capteurs : http://localhost:8080/capteurs
- Console MQTT : http://localhost:8080/mqtt
- Historique des mesures : http://localhost:8080/mesures
- Dashboard temps réel : http://localhost:8080/dashboard

---

## 15. Lancement du simulateur Python

Installer la dépendance Python une seule fois :

```powershell
python -m pip install paho-mqtt
```

Lancer la simulation (données simulées uniquement) :

```powershell
python scripts/simulateur_meteo.py --sensors C01,C02,C03 --interval 3
```

Pour tester manuellement avec Mosquitto CLI :

```powershell
mosquitto_pub -h localhost -t meteo/capteur/C01/data -q 1 -m "{\"sensorId\":\"C01\",\"temperature\":22.5,\"humidity\":65}"
```

---

## 16. Commandes de test

### Tests automatisés JUnit 5 & Spring Boot Test

```powershell
mvn test
```

### Vérification directe en base PostgreSQL

```powershell
psql -U stationmeteo -d stationmeteo -c "SELECT * FROM mesure WHERE capteur_id = 'C01' ORDER BY horodatage DESC LIMIT 5;"
```

---

## 17. Captures d'écran à ajouter (Livrables soutenance)

1. **Étape 1** : Page d'accueil dynamique (`http://localhost:8080/`).
2. **Étape 2** : Formulaire de création d'un capteur affichant les erreurs de validation Jakarta.
3. **Étape 3** : Extrait de logs + Console web MQTT (`/mqtt`) montrant la réception d'un message JSON.
4. **Étape 4** : Résultat d'une requête SQL `psql` montrant les mesures persistées + page `/mesures`.
5. **Étape 5** : Dashboard temps réel (`/dashboard`) avec les courbes Chart.js mises à jour en direct via WebSocket STOMP.

---

## 18. Difficultés rencontrées et solutions

1. **Conflit de version Java (JDK 24 présent vs JDK 17 LTS imposé)** : installation d'Eclipse Temurin JDK 17 LTS et configuration de `JAVA_HOME` + `PATH` utilisateur pour garantir la reproductibilité du build Spring Boot `3.5.16`.
2. **Dépendance Paho MQTT optionnelle dans Spring Integration 6** : `spring-integration-mqtt` ne déclare pas `org.eclipse.paho.client.mqttv3` en dépendance transitive obligatoire ; ajout explicite de `org.eclipse.paho.client.mqttv3:1.2.5` dans `pom.xml`.
3. **Requêtes de filtrage dynamique sous PostgreSQL + Hibernate 6** : utilisation de `JpaSpecificationExecutor` (prédicats dynamiques uniquement sur les critères non nuls) au lieu de clauses JPQL `:param IS NULL` afin d'éviter les erreurs de typage SQL de paramètres `NULL` sous PostgreSQL.
4. **Sécurisation des identifiants locaux** : externalisation des paramètres PostgreSQL dans `application-local.properties` (exclu de Git via `.gitignore`).
