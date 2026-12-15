# TP Blockchain : Introduction Blockchain

Mini-blockchain écrite en Java, réalisée dans le cadre du cours *Introduction Blockchain*.

Le projet illustre :

- la **chaîne de blocs** : chaque bloc contient le hash du précédent ;
- la **preuve de travail** (*proof of work*) : minage avec une difficulté configurable ;
- la **validation de la chaîne** : détection d'un bloc modifié ;
- les **portefeuilles** (`Wallet`) : paires de clés ECDSA ;
- les **transactions** signées, avec le modèle **UTXO**.

## Prérequis

- Java JDK 11 ou plus récent (`javac -version` pour vérifier)
- Aucun outil de build (Maven, Gradle) : la compilation se fait avec `javac`

Les bibliothèques sont déjà fournies dans `lib/` :

| Bibliothèque | Fichier | Rôle |
|---|---|---|
| Gson | `gson-2.6.2.jar` | Sérialisation JSON des blocs |
| BouncyCastle | `bcprov-jdk15on-159.jar` | Cryptographie (ECDSA) |

## Structure du projet

```
TP-Perso/
├── lib/                  # Bibliothèques (.jar)
├── src/                  # Racine des sources
│   ├── App.java          # Point d'entrée (pas de package)
│   ├── models/           # package models
│   │   ├── Bloc.java
│   │   ├── Ledger.java             # Stockage global des UTXO
│   │   ├── Transaction.java
│   │   ├── TransactionInput.java
│   │   ├── TransactionOutput.java
│   │   └── Wallet.java
│   └── utils/            # package utils
│       └── StringUtil.java         # SHA-256, ECDSA, JSON
├── bin/                  # Classes compilées (généré)
├── .project              # Configuration du projet pour l'éditeur (jdtls)
└── .classpath
```

> Règle : la déclaration `package` d'un fichier correspond à son chemin depuis `src/`.
> `src/models/Bloc.java` déclare donc `package models;`.

## Compilation

Depuis la racine du projet (`TP-Perso/`) :

```bash
rm -rf bin && mkdir bin
javac -cp "lib/*" -d bin $(find src -name "*.java")
```

L'option `-d bin` place les `.class` dans `bin/` en recréant l'arborescence des packages (`bin/models/`, `bin/utils/`).

## Exécution

```bash
java -cp "bin:lib/*" App
```

Sous Windows, le séparateur du classpath est `;` au lieu de `:` :

```bat
javac -cp "lib/*" -d bin src\App.java src\models\*.java src\utils\*.java
java -cp "bin;lib/*" App
```

### Tout en une commande

```bash
rm -rf bin && mkdir bin && javac -cp "lib/*" -d bin $(find src -name "*.java") && java -cp "bin:lib/*" App
```

## Résultat attendu

Le programme mine plusieurs blocs, affiche leur contenu en JSON, puis vérifie la chaîne :

```
Bloc miné : 000a59ae...
...
Blockchain valide ? true
Bloc 3 : hash invalide (contenu modifié)
Blockchain valide ? false
```

Les hashs et les `nonce` changent à chaque exécution, car le timestamp fait partie du hash.

## Configuration

- **Difficulté du minage** : variable `level` dans `App.java` (par défaut `2`, donc un hash doit commencer par `00`). Plus elle est élevée, plus le minage est lent.

## Utilisation dans un éditeur

Le projet contient un `.project` et un `.classpath` qui indiquent à l'éditeur (VS Code, Zed, Eclipse) :

- que `src/` est la racine des sources ;
- quels JAR de `lib/` utiliser.

Ouvre toujours le dossier `TP-Perso/` comme racine du projet. Si tu ajoutes un JAR dans `lib/`, ajoute aussi une ligne `<classpathentry kind="lib" path="lib/xxx.jar"/>` dans `.classpath`, puis redémarre le serveur de langage.

## Auteur

Rouchdane : Introduction Blockchain, 2026
