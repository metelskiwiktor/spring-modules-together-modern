# Faza 3: JWT i Spring Security

## Opis
Implementacja pełnego systemu autentykacji i autoryzacji z użyciem JWT (JSON Web Token) i Spring Security.
Hashowanie haseł za pomocą BCrypt, logowanie z generowaniem tokenów JWT oraz zabezpieczenie endpointów.

## Zmiany względem Fazy 2

### 1. Nowe zależności Maven (pom.xml)

```xml
<!-- JWT -->
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-api</artifactId>
    <version>0.11.5</version>
</dependency>
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-impl</artifactId>
    <version>0.11.5</version>
    <scope>runtime</scope>
</dependency>
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-jackson</artifactId>
    <version>0.11.5</version>
    <scope>runtime</scope>
</dependency>

<!-- Spring Security -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security</artifactId>
</dependency>
```

### 2. Konfiguracja JWT (application.properties)

```properties
# JWT Configuration
jwt.secret=my-very-secret-key-for-jwt-token-generation-must-be-long-enough-for-hs256
jwt.expiration=86400000
```

- `jwt.secret` - klucz do podpisywania tokenów (min. 256 bitów dla HS256)
- `jwt.expiration` - czas życia tokena w milisekundach (24h)

### 3. Security Components

#### JwtUtil (security/JwtUtil.java)
Komponent do zarządzania JWT tokenami.

**Funkcje:**
- `generateToken(username)` - generuje JWT token
- `getUsernameFromToken(token)` - wyciąga username z tokena
- `validateToken(token)` - weryfikuje poprawność tokena
- `isTokenExpired(token)` - sprawdza czy token wygasł

**Adnotacje:**
- `@Component` - zarządzany przez Spring
- `@Value` - wstrzykiwanie konfiguracji z properties

#### CustomUserDetailsService (service/CustomUserDetailsService.java)
Implementacja Spring Security `UserDetailsService`.

**Rola:**
- Ładuje użytkownika z bazy danych po username
- Konwertuje `User` (nasza encja) na `UserDetails` (Spring Security)
- Używane przez Spring Security do autentykacji

#### JwtAuthenticationFilter (security/JwtAuthenticationFilter.java)
Filtr Spring Security do obsługi JWT.

**Działanie:**
1. Wyciąga token z nagłówka `Authorization: Bearer <token>`
2. Waliduje token przez `JwtUtil`
3. Ładuje użytkownika przez `UserDetailsService`
4. Ustawia autentykację w `SecurityContextHolder`
5. Przepuszcza request dalej

**Ważne:**
- Rozszerza `OncePerRequestFilter` (wykonuje się raz na request)
- Zintegrowany z Spring Security context

#### JwtAuthenticationEntryPoint (security/JwtAuthenticationEntryPoint.java)
Handler błędów autoryzacji.

**Rola:**
- Przechwytuje wyjątki autentykacji
- Zwraca 401 UNAUTHORIZED w formacie JSON
- Implementuje `AuthenticationEntryPoint`

### 4. Spring Security Configuration (config/SecurityConfig.java)

```java
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/register", "/api/login", "/h2-console/**").permitAll()
                .anyRequest().authenticated()
            )
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
```

**Konfiguracja:**
- **CSRF disabled** - nie potrzebne dla REST API z JWT
- **Endpoint whitelist** - `/api/register`, `/api/login` publiczne
- **STATELESS session** - brak sesji HTTP, tylko JWT
- **JWT filter** - dodany przed standardowym filtrem Spring Security

### 5. Hashowanie haseł (UserService.java)

**Rejestracja:**
```java
user.setPassword(passwordEncoder.encode(request.getPassword()));
```

**Logowanie:**
```java
if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
    throw new InvalidCredentialsException("Invalid username or password");
}
```

- `BCryptPasswordEncoder` (12 rounds) wstrzyknięty przez Spring
- Hasła nigdy nie są przechowywane w plain text

### 6. Nowe endpointy

#### POST /api/login
**Request:**
```json
{
  "username": "testuser",
  "password": "password123"
}
```

**Response (200 OK):**
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "username": "testuser",
  "message": "Login successful"
}
```

**Response (401 UNAUTHORIZED):**
```json
{
  "error": "Invalid username or password"
}
```

#### GET /api/profile
**Headers:**
```
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

**Response (200 OK):**
```json
{
  "id": 1,
  "username": "testuser",
  "email": "test@example.com"
}
```

**Response (401 UNAUTHORIZED):**
```json
{
  "error": "Unauthorized: Full authentication is required to access this resource"
}
```

### 7. Controller z Spring Security (UserController.java)

**Przed (własne rozwiązanie):**
```java
@GetMapping("/profile")
public ResponseEntity<ProfileResponse> getProfile(HttpServletRequest request) {
    String username = (String) request.getAttribute("username");
    // ...
}
```

**Po (Spring Security):**
```java
@GetMapping("/profile")
public ResponseEntity<ProfileResponse> getProfile(@AuthenticationPrincipal UserDetails userDetails) {
    String username = userDetails.getUsername();
    // ...
}
```

- `@AuthenticationPrincipal` - automatyczne wstrzykiwanie zalogowanego użytkownika
- Spring Security zarządza kontekstem autentykacji

## Testowanie

### 1. Uruchomienie
```bash
mvn spring-boot:run
```

### 2. Rejestracja
```bash
curl -X POST http://localhost:8080/api/register \
  -H "Content-Type: application/json" \
  -d '{"username":"john","password":"secret123","email":"john@example.com"}'
```

### 3. Logowanie
```bash
curl -X POST http://localhost:8080/api/login \
  -H "Content-Type: application/json" \
  -d '{"username":"john","password":"secret123"}'
```

Skopiuj otrzymany token.

### 4. Profil (z tokenem)
```bash
curl -X GET http://localhost:8080/api/profile \
  -H "Authorization: Bearer <TWÓJ_TOKEN>"
```

### 5. Profil (bez tokena) - błąd
```bash
curl -X GET http://localhost:8080/api/profile
```

## Kluczowe różnice: Własne vs Spring Security

| Aspekt | Własne rozwiązanie | Spring Security |
|--------|-------------------|-----------------|
| Filter | Własny `OncePerRequestFilter` | Zintegrowany z `SecurityFilterChain` |
| Authentication context | `request.setAttribute()` | `SecurityContextHolder` |
| User injection | `HttpServletRequest` | `@AuthenticationPrincipal` |
| Error handling | Ręczne w filtrze | `AuthenticationEntryPoint` |
| Configuration | Programistyczne | Deklaratywne `SecurityFilterChain` |
| Session management | Brak wsparcia | `SessionCreationPolicy.STATELESS` |
| Endpoint security | Ręczne w filtrze | `authorizeHttpRequests()` |

## Zalety Spring Security

1. **Standardowe rozwiązanie** - zgodność ze standardami Spring
2. **Bogaty ekosystem** - integracja z innymi modułami Spring
3. **Testowanie** - `@WithMockUser`, `@WithUserDetails`
4. **Method security** - `@PreAuthorize`, `@Secured`
5. **CORS** - wbudowana konfiguracja
6. **CSRF protection** - opcjonalne dla REST API
7. **Session management** - elastyczna konfiguracja
8. **Remember-me** - gotowe wsparcie

## Flow autentykacji

```
1. POST /api/register → BCrypt hash → Save to DB
2. POST /api/login → BCrypt verify → Generate JWT → Return token
3. GET /api/profile (with JWT) → JwtAuthenticationFilter →
   Validate token → Load UserDetails → Set SecurityContext →
   Controller receives @AuthenticationPrincipal
```

## Bezpieczeństwo

✅ **Hasła hashowane** - BCrypt z 12 rounds
✅ **JWT signed** - HS256 z secret key
✅ **Stateless** - brak sesji HTTP
✅ **Token expiration** - 24h TTL
✅ **Public endpoints** - `/register`, `/login`
✅ **Protected endpoints** - `/profile` wymaga JWT
