# Faza 1: Rejestracja użytkownika (User Registration)

## Opis
Implementacja podstawowej funkcjonalności rejestracji użytkowników z użyciem Spring Boot i Spring Web.
Repozytorium działa w pamięci (in-memory), bez bazy danych.

## Struktura projektu

### 1. Konfiguracja Maven (pom.xml)

**Główne zależności:**
- `spring-boot-starter-web` - obsługa REST API
- `spring-boot-starter-validation` - walidacja danych wejściowych (Jakarta Validation)

### 2. Model danych

#### User (model/User.java)
Podstawowa klasa reprezentująca użytkownika w systemie.

**Pola:**
- `id` (Long) - unikalny identyfikator
- `username` (String) - nazwa użytkownika
- `password` (String) - hasło (na razie w plain text)
- `email` (String) - adres email

### 3. DTO (Data Transfer Objects)

#### RegisterRequest (dto/RegisterRequest.java)
Obiekt żądania rejestracji z walidacją.

**Walidacje:**
- `username` - wymagane, minimum 3 znaki
- `password` - wymagane, minimum 6 znaków
- `email` - wymagane, poprawny format email

#### UserResponse (dto/UserResponse.java)
Obiekt odpowiedzi zwracany po rejestracji (bez hasła).

**Pola:**
- `id` - ID użytkownika
- `username` - nazwa użytkownika
- `email` - adres email
- `message` - komunikat potwierdzający

### 4. Repository

#### UserRepository (repository/UserRepository.java)
Interfejs definiujący operacje na użytkownikach.

**Metody:**
- `save(User user)` - zapisuje użytkownika
- `findByUsername(String username)` - wyszukuje po nazwie
- `existsByUsername(String username)` - sprawdza czy username istnieje
- `existsByEmail(String email)` - sprawdza czy email istnieje

#### InMemoryUserRepository (repository/InMemoryUserRepository.java)
Implementacja repozytorium przechowująca dane w pamięci.

**Szczegóły:**
- Używa `ArrayList<User>` do przechowywania użytkowników
- `AtomicLong` do generowania unikalnych ID
- Oznaczona adnotacją `@Repository`

### 5. Service

#### UserService (service/UserService.java)
Logika biznesowa rejestracji użytkowników.

**Funkcjonalność:**
- Sprawdza czy username już istnieje
- Sprawdza czy email już istnieje
- Zapisuje nowego użytkownika
- Rzuca `UserAlreadyExistsException` w przypadku konfliktu

**Dependency Injection:**
- Wstrzykiwanie przez konstruktor (constructor injection)

### 6. Controller

#### UserController (controller/UserController.java)
REST API do rejestracji użytkowników.

**Endpoint:**
- `POST /api/users/register`
- Przyjmuje JSON z danymi użytkownika
- Zwraca status 201 CREATED po sukcesie
- Automatyczna walidacja przez `@Valid`

**Przykładowe żądanie:**
```json
{
  "username": "john_doe",
  "password": "secret123",
  "email": "john@example.com"
}
```

**Przykładowa odpowiedź:**
```json
{
  "id": 1,
  "username": "john_doe",
  "email": "john@example.com",
  "message": "User registered successfully"
}
```

### 7. Exception Handling

#### UserAlreadyExistsException (exception/UserAlreadyExistsException.java)
Wyjątek rzucany gdy username lub email już istnieje.

#### GlobalExceptionHandler (exception/GlobalExceptionHandler.java)
Globalny handler wyjątków dla całej aplikacji.

**Obsługuje:**
- `UserAlreadyExistsException` → 409 CONFLICT
- `MethodArgumentNotValidException` → 400 BAD_REQUEST (błędy walidacji)
- `Exception` → 500 INTERNAL_SERVER_ERROR (ogólne błędy)

**Przykładowa odpowiedź błędu walidacji:**
```json
{
  "errors": {
    "username": "Username must be at least 3 characters",
    "email": "Invalid email format"
  }
}
```

**Przykładowa odpowiedź konfliktu:**
```json
{
  "error": "Username already exists"
}
```

### 8. Konfiguracja (application.properties)

```properties
server.port=8080
logging.level.pl.wiktor.springmodulestogethermodern=INFO
```

## Uruchomienie aplikacji

```bash
mvn spring-boot:run
```

Aplikacja startuje na porcie 8080.

## Testowanie

### Pomyślna rejestracja:
```bash
curl -X POST http://localhost:8080/api/users/register \
  -H "Content-Type: application/json" \
  -d '{"username":"testuser","password":"password123","email":"test@example.com"}'
```

### Błąd walidacji:
```bash
curl -X POST http://localhost:8080/api/users/register \
  -H "Content-Type: application/json" \
  -d '{"username":"ab","password":"123","email":"invalid"}'
```

### Duplikat username:
```bash
curl -X POST http://localhost:8080/api/users/register \
  -H "Content-Type: application/json" \
  -d '{"username":"testuser","password":"password123","email":"other@example.com"}'
```

## Kluczowe różnice względem wersji legacy

| Legacy (Servlet) | Modern (Spring Boot) |
|-----------------|---------------------|
| HttpServlet | @RestController |
| Ręczne parsowanie JSON (ObjectMapper) | Automatyczne przez Spring |
| Ręczna walidacja w kodzie | Jakarta Validation (@Valid) |
| Ręczne ustawianie statusów HTTP | ResponseEntity z HttpStatus |
| Singleton pattern (getInstance) | Spring Dependency Injection |
| Try-catch w servlet | @RestControllerAdvice |
| web.xml konfiguracja | Adnotacje (@RequestMapping) |
