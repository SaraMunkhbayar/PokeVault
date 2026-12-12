# PokeVault

PokeVault is a CS 166 database application for managing Pokémon trading card collections. Its Java Swing interface uses FlatLaf and connects to PostgreSQL through JDBC.

## Requirements

- JDK 17 or newer
- Apache Maven
- A running PostgreSQL server and the `psql` command-line client
- A PostgreSQL role with a password that can create the development database, or an empty database created for that role by an administrator

Run the following commands from the repository root. VS Code is optional.

## 1. Initialize the database

Replace `YOUR_PG_USER` with your PostgreSQL role. The examples assume PostgreSQL listens on localhost port 5432. If an administrator has already created an empty database for you, skip the first command and use that database name in the remaining steps.

```bash
psql -h localhost -p 5432 -U YOUR_PG_USER -d postgres -c "CREATE DATABASE pokebase;"
psql -h localhost -p 5432 -U YOUR_PG_USER -d pokebase -f sql/setup.sql
```

`sql/setup.sql` creates the tables and indexes, loads sample data, and checks sample row counts and constraints. A successful run ends with `Setup finished: every check above passed.`

**Use a fresh development database.** Rerunning the setup script drops the PokeVault tables in the target database and replaces their contents with the sample data.

## 2. Configure the application

Create `db.properties` in the repository root with these three lines. Replace the example user and password with those for your database. Match the host, port, and database name to your PostgreSQL setup.

```properties
db.url=jdbc:postgresql://localhost:5432/pokebase
db.user=YOUR_PG_USER
db.password=YOUR_PG_PASSWORD
```

Git ignores `db.properties`. Keep your database credentials in that local file.

## 3. Build and run

```bash
mvn clean package
mvn compile exec:java
```

The second command starts the Swing application. Open **Collectors** and confirm that the three sample collectors appear. In VS Code, you can also run `src/main/java/pokebase/App.java` with the repository root as the working directory.

## SQL reports and indexing results

Run the six SQL reports against the sample database with:

```bash
psql -h localhost -p 5432 -U YOUR_PG_USER -d pokebase -v ON_ERROR_STOP=1 -f sql/queries.sql
```

The candidate indexes are in [sql/indexes.sql](sql/indexes.sql). The [benchmark log](sql/perf/results/report-index-explain.txt) contains the before-and-after execution plans and timings.
