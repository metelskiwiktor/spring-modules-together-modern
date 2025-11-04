# Faza 2: Baza danych H2 (H2 Database)

## Opis
Migracja z in-memory repository do bazy danych H2 z użyciem Spring Data JPA.
Zastąpienie ręcznej implementacji repozytorium prostym interfejsem, który Spring Data JPA automatycznie implementuje.

## Zmiany względem Fazy 1

### 1. Nowe zależności Maven (pom.xml)

**Dodane zależności:**
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-jpa</artifactId>
</dependency>

<dependency>
    <groupId>com.h2database</groupId>
    <artifactId>h2</artifactId>
    <scope>runtime</scope>
</dependency>
```

- `spring-boot-starter-data-jpa` - Spring Data JPA z Hibernate
- `h2` - baza danych H2 (runtime scope, bo driver)

### 2. Konfiguracja bazy danych (application.properties)

**Konfiguracja H2:**
```properties
# H2 Database Configuration
spring.datasource.url=jdbc:h2:mem:testdb
spring.datasource.driverClassName=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=
```

- `jdbc:h2:mem:testdb` - baza danych w pamięci (dane tracone po restarcie)
- Domyślny użytkownik: `sa`, bez hasła

**Konfiguracja JPA/Hibernate:**
```properties
# JPA/Hibernate Configuration
spring.jpa.database-platform=org.hibernate.dialect.H2Dialect
spring.jpa.hibernate.ddl-auto=create-drop
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
```

- `ddl-auto=create-drop` - tworzy schemat przy starcie, usuwa przy zamknięciu
- `show-sql=true` - wyświetla SQL w konsoli
- `format_sql=true` - formatuje SQL dla czytelności

**H2 Console (do debugowania):**
```properties
# H2 Console (optional - for debugging)
spring.h2.console.enabled=true
spring.h2.console.path=/h2-console
```

- Dostęp: http://localhost:8080/h2-console
- JDBC URL: `jdbc:h2:mem:testdb`

**Dodatkowe logowanie:**
```properties
logging.level.org.hibernate.SQL=DEBUG
```

### 3. User Entity z adnotacjami JPA (model/User.java)

**Przed (Faza 1):**
```java
public class User {
    private Long id;
    private String username;
    private String password;
    private String email;
    // ...
}
```

**Po (Faza 2):**
```java
@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false, unique = true, length = 100)
    private String email;
    // ...
}
```

**Adnotacje JPA:**
- `@Entity` - oznacza klasę jako encję JPA
- `@Table(name = "users")` - nazwa tabeli w bazie danych
- `@Id` - klucz główny
- `@GeneratedValue(strategy = IDENTITY)` - auto-increment przez bazę
- `@Column` - konfiguracja kolumny:
  - `nullable = false` - NOT NULL
  - `unique = true` - unikalność (username, email)
  - `length` - maksymalna długość

### 4. UserRepository z Spring Data JPA (repository/UserRepository.java)

**Przed (Faza 1):**
```java
public interface UserRepository {
    User save(User user);
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
}
```

**Po (Faza 2):**
```java
@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
}
```

**Kluczowe zmiany:**
- Rozszerza `JpaRepository<User, Long>` (entity type, ID type)
- Usunięto metodę `save()` - dziedziczona z JpaRepository
- Spring Data JPA automatycznie tworzy implementację w runtime
- Metody generowane na podstawie nazwy (Query Methods):
  - `findByUsername` → `SELECT * FROM users WHERE username = ?`
  - `existsByUsername` → `SELECT COUNT(*) > 0 FROM users WHERE username = ?`
  - `existsByEmail` → `SELECT COUNT(*) > 0 FROM users WHERE email = ?`

### 5. Usunięte pliki

**InMemoryUserRepository.java - USUNIĘTY**

Ręczna implementacja z ArrayList została całkowicie zastąpiona przez Spring Data JPA.

```java
// TA KLASA ZOSTAŁA USUNIĘTA
@Repository
public class InMemoryUserRepository implements UserRepository {
    private final List<User> users = new ArrayList<>();
    private final AtomicLong idGenerator = new AtomicLong(1);
    // ...
}
```

### 6. Bez zmian

**UserService, UserController, GlobalExceptionHandler, DTOs**
- Pozostały bez zmian
- Działają z tym samym interfejsem UserRepository
- Nie wiedzą czy używają in-memory czy bazy danych (abstrakcja)

## Jak działa Spring Data JPA

### Query Methods
Spring Data JPA automatycznie implementuje metody na podstawie ich nazwy:

| Nazwa metody | Wygenerowane SQL |
|-------------|------------------|
| `findByUsername(String username)` | `SELECT * FROM users WHERE username = ?` |
| `existsByUsername(String username)` | `SELECT COUNT(*) > 0 FROM users WHERE username = ?` |
| `existsByEmail(String email)` | `SELECT COUNT(*) > 0 FROM users WHERE email = ?` |
| `save(User user)` | `INSERT` lub `UPDATE` (zależnie od ID) |
| `findById(Long id)` | `SELECT * FROM users WHERE id = ?` |
| `findAll()` | `SELECT * FROM users` |
| `deleteById(Long id)` | `DELETE FROM users WHERE id = ?` |

### DDL-Auto Modi

| Mode | Opis |
|------|------|
| `create` | Tworzy schemat przy starcie, nie usuwa przy zamknięciu |
| `create-drop` | Tworzy przy starcie, usuwa przy zamknięciu (używane teraz) |
| `update` | Aktualizuje schemat, nie usuwa danych |
| `validate` | Tylko waliduje schemat, nie modyfikuje |
| `none` | Nic nie robi (produkcja + Flyway/Liquibase) |

## Testowanie

### 1. Uruchomienie aplikacji
```bash
mvn spring-boot:run
```

### 2. Rejestracja użytkownika
```bash
curl -X POST http://localhost:8080/register \
  -H "Content-Type: application/json" \
  -d '{"username":"testuser","password":"password123","email":"test@example.com"}'
```

### 3. Sprawdzenie w H2 Console

1. Otwórz: http://localhost:8080/h2-console
2. Parametry połączenia:
   - **JDBC URL:** `jdbc:h2:mem:testdb`
   - **User Name:** `sa`
   - **Password:** (puste)
3. Kliknij "Connect"
4. Wykonaj zapytanie:
```sql
SELECT * FROM users;
```

### 4. SQL w logach

Po rejestracji zobaczysz w konsoli:
```sql
Hibernate:
    insert
    into
        users
        (email, password, username)
    values
        (?, ?, ?)
```

## Zalety Spring Data JPA

| Aspekt | In-Memory (Faza 1) | Spring Data JPA (Faza 2) |
|--------|-------------------|-------------------------|
| Kod repozytorium | ~40 linii implementacji | ~5 linii interfejsu |
| Trwałość danych | Tylko w pamięci | Baza danych H2 |
| Generowanie ID | Ręczne (AtomicLong) | Automatyczne (database) |
| Thread-safety | Wymaga synchronizacji | Zapewnione przez framework |
| Transakcje | Brak | Automatyczne przez @Transactional |
| Zapytania SQL | Ręczne w Javie | Generowane automatycznie |
| Testowanie | Trudne (singleton) | Łatwe (dependency injection) |

## Kluczowe różnice względem legacy

| Legacy (JDBC) | Modern (Spring Data JPA) |
|--------------|-------------------------|
| Ręczne połączenia JDBC | Connection pool zarządzany przez Spring |
| Ręczne tworzenie SQL | Query Methods lub JPQL |
| ResultSet mapping | Automatyczny object mapping |
| Try-catch-finally | @Transactional |
| DAO pattern | Repository pattern |
| Ręczne zarządzanie transakcjami | Deklaratywne transakcje |

