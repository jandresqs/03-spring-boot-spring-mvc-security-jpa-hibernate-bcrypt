# 🔐 Spring Boot MVC Security Demo – JPA / Hibernate / bcrypt Authentication

This project extends the previous JDBC authentication example by integrating **Spring Data JPA (Hibernate)** for database access, **bcrypt** for password encoding, and a **custom `UserDetailsService`** with `DaoAuthenticationProvider`. It demonstrates a more flexible and production‑ready approach to user authentication and role‑based authorization using JPA entities and a service layer.

---

## 🛠️ Technologies Added / Updated

| Category                | Technology                                                                               | Icon |
|-------------------------|------------------------------------------------------------------------------------------|------|
| **ORM**                 | Spring Data JPA (Hibernate)                                                              | 🗃️   |
| **Security**            | Spring Security with `DaoAuthenticationProvider`, custom `UserDetailsService`            | 🔐   |
| **Password Encoding**   | `BCryptPasswordEncoder` (bcrypt)                                                         | 🔑   |
| **Database**            | MySQL (via JPA)                                                                          | 🗄️   |
| **Frontend**            | Thymeleaf, Bootstrap (same as before)                                                    | 🎨   |

---

## 📁 Project Structure (Updated)

```
03-spring-boot-spring-mvc-security-jpa-hibernate-bcrypt/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── dev/jaqs/springboot/demosecurity/
│   │   │       ├── DemosecurityApplication.java                # 🚪 Main class
│   │   │       ├── controller/
│   │   │       │   ├── DemoController.java
│   │   │       │   └── LoginController.java
│   │   │       ├── security/
│   │   │       │   └── DemoSecurityConfig.java                 # 🔐 New security config
│   │   │       ├── service/
│   │   │       │   ├── UserService.java (extends UserDetailsService)
│   │   │       │   └── UserServiceImpl.java
│   │   │       ├── dao/
│   │   │       │   ├── UserDao.java (interface)
│   │   │       │   ├── UserDaoImpl.java (JPA implementation)
│   │   │       │   ├── RoleDao.java
│   │   │       │   └── RoleDaoImpl.java
│   │   │       └── entity/
│   │   │           ├── User.java                               # 🧱 JPA entity
│   │   │           └── Role.java
│   │   └── resources/
│   │       ├── static/css/style.css
│   │       ├── templates/ (same HTML files)
│   │       └── application.properties                          # ⚙️ Datasource + JPA
│   └── test/
└── pom.xml                                                      # 📦 Added spring-boot-starter-data-jpa
```

---

## 🗄️ Database Schema (JPA Entities)

The database schema is now managed by JPA entities. The tables are:

### Table `user`

| Column     | Type         | Description                |
|------------|--------------|----------------------------|
| id         | bigint       | Primary key (auto-increment)|
| username   | varchar(50)  | Unique username            |
| password   | varchar(68)  | bcrypt‑encoded password    |
| enabled    | tinyint(1)   | 1 = active, 0 = disabled   |

### Table `role`

| Column     | Type         | Description                |
|------------|--------------|----------------------------|
| id         | bigint       | Primary key                |
| name       | varchar(50)  | Role name (e.g., `ROLE_EMPLOYEE`) |

### Table `users_roles` (join table)

| Column     | Type         | Description                |
|------------|--------------|----------------------------|
| user_id    | bigint       | Foreign key to `user.id`   |
| role_id    | bigint       | Foreign key to `role.id`   |

---

## 🧱 JPA Entities

### `User.java`

```java
@Entity
@Table(name = "user")
public class User {
    @Id @GeneratedValue(strategy = IDENTITY)
    private Long id;

    @Column(name = "username")
    private String userName;

    @Column(name = "password")
    private String password;

    @Column(name = "enabled")
    private boolean enabled;

    @ManyToMany(fetch = FetchType.EAGER, cascade = CascadeType.ALL)
    @JoinTable(name = "users_roles",
        joinColumns = @JoinColumn(name = "user_id"),
        inverseJoinColumns = @JoinColumn(name = "role_id"))
    private Collection<Role> roles;
    // constructors, getters, setters...
}
```

- `@ManyToMany(fetch = EAGER)` loads roles together with the user (simplifies authorization).
- The join table `users_roles` links users and roles.

### `Role.java`

```java
@Entity
@Table(name = "role")
public class Role {
    @Id @GeneratedValue(strategy = IDENTITY)
    private Long id;

    @Column(name = "name")
    private String name;   // e.g., "ROLE_EMPLOYEE"
    // ...
}
```

---

## 📡 DAO Layer with JPA

DAOs use `EntityManager` to query the database.

### `UserDaoImpl.java`

```java
@Repository
public class UserDaoImpl implements UserDao {
    private EntityManager entityManager;

    @Override
    public User findByUserName(String theUserName) {
        TypedQuery<User> theQuery = entityManager
            .createQuery("from User where userName=:uName and enabled=true", User.class);
        theQuery.setParameter("uName", theUserName);
        try {
            return theQuery.getSingleResult();
        } catch (Exception e) {
            return null;
        }
    }
}
```

### `RoleDaoImpl.java` (similar, finds role by name)

---

## 🧠 Service Layer – Custom `UserDetailsService`

### `UserService.java` (interface)

```java
public interface UserService extends UserDetailsService {
    User findByUserName(String userName);
}
```

### `UserServiceImpl.java`

```java
@Service
public class UserServiceImpl implements UserService {
    private UserDao userDao;
    private RoleDao roleDao;

    @Override
    public UserDetails loadUserByUsername(String userName) {
        User user = userDao.findByUserName(userName);
        if (user == null)
            throw new UsernameNotFoundException("Invalid username or password.");

        return new org.springframework.security.core.userdetails.User(
                user.getUserName(),
                user.getPassword(),
                mapRolesToAuthorities(user.getRoles())
        );
    }

    private Collection<? extends GrantedAuthority> mapRolesToAuthorities(Collection<Role> roles) {
        return roles.stream()
                .map(role -> new SimpleGrantedAuthority(role.getName()))
                .collect(Collectors.toList());
    }
}
```

- `loadUserByUsername` is called by Spring Security during authentication.
- It retrieves the `User` entity (including roles) and converts it into a Spring Security `UserDetails` object.
- Roles are mapped to `GrantedAuthority` objects (with the `ROLE_` prefix already in the role name).

---

## 🔐 Security Configuration – `DemoSecurityConfig.java`

The configuration class now defines three beans:

```java
@Configuration
public class DemoSecurityConfig {

    // 1. Password encoder (bcrypt)
    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // 2. Authentication provider (DaoAuthenticationProvider)
    @Bean
    public DaoAuthenticationProvider authenticationProvider(UserService userService) {
        DaoAuthenticationProvider auth = new DaoAuthenticationProvider();
        auth.setUserDetailsService(userService);      // custom UserDetailsService
        auth.setPasswordEncoder(passwordEncoder());   // bcrypt encoder
        return auth;
    }

    // 3. Security filter chain (authorization rules)
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(configurer ->
                configurer
                        .requestMatchers("/").hasRole("EMPLOYEE")
                        .requestMatchers("/leaders/**").hasRole("MANAGER")
                        .requestMatchers("/systems/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                .formLogin(form ->
                        form
                                .loginPage("/showMyLoginPage")
                                .loginProcessingUrl("/authenticateTheUser")
                                .permitAll()
                )
                .logout(logout -> logout.permitAll())
                .exceptionHandling(configurer ->
                        configurer.accessDeniedPage("/access-denied")
                );
        return http.build();
    }
}
```

### 🔍 What changed from the JDBC version?

| Aspect                | JDBC version                              | JPA version                                   |
|-----------------------|-------------------------------------------|-----------------------------------------------|
| **UserDetailsManager**| `JdbcUserDetailsManager` with custom SQL | Custom `UserDetailsService` (JPA)             |
| **Authentication**    | Built‑in JDBC queries                     | `DaoAuthenticationProvider` + custom service  |
| **Password Encoding** | `{noop}` (plain)                          | `BCryptPasswordEncoder` (bcrypt)               |
| **Role Mapping**      | Automatic (SQL returns roles)             | Manual mapping in service (`mapRolesToAuthorities`) |
| **Database Access**   | Direct JDBC                               | JPA / Hibernate (entities, EntityManager)     |

---

## 🔄 Authentication Flow (JPA + bcrypt)

```mermaid
sequenceDiagram
    participant User
    participant LoginForm
    participant AuthFilter as UsernamePasswordAuthenticationFilter
    participant AuthProvider as DaoAuthenticationProvider
    participant UserService as UserServiceImpl
    participant UserDao as UserDaoImpl
    participant DB as Database

    User->>LoginForm: Enters username/password
    LoginForm->>AuthFilter: POST /authenticateTheUser
    AuthFilter->>AuthProvider: authenticate()
    AuthProvider->>UserService: loadUserByUsername(username)
    UserService->>UserDao: findByUserName(username)
    UserDao->>DB: JPA query (JPQL)
    DB-->>UserDao: User entity (with roles)
    UserDao-->>UserService: User entity
    UserService->>UserService: mapRolesToAuthorities()
    UserService-->>AuthProvider: UserDetails object
    AuthProvider->>AuthProvider: passwordEncoder.matches(rawPassword, storedHash)
    AuthProvider-->>AuthFilter: Authentication (success) or exception (failure)
    AuthFilter-->>User: Redirect to home (success) or login?error (failure)
```

---

## ⚙️ Application Properties

```properties
spring.application.name=demosecurity

# Datasource
spring.datasource.url=jdbc:mysql://localhost:3306/employee_directory
spring.datasource.username=springstudent
spring.datasource.password=springstudent

# JPA / Hibernate
spring.jpa.hibernate.ddl-auto=validate        # or update, create-drop, etc.
spring.jpa.show-sql=true                       # optional (logs SQL)
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQL8Dialect
```

- `ddl-auto=validate` is recommended for production (checks schema matches entities). For development you may use `update` to auto‑create tables.

---

## 🔑 Password Encoding with bcrypt

Passwords in the database must be encoded with bcrypt. You can generate them using an online tool or a simple Java snippet:

```java
System.out.println(new BCryptPasswordEncoder().encode("test123"));
```

Example encoded password for `test123`:  
`$2a$10$dMp8UJcKpZ9y...` (60 characters)

Insert sample users:

```sql
INSERT INTO user (username, password, enabled) VALUES
('john',  '$2a$10$...', 1),
('mary',  '$2a$10$...', 1),
('susan', '$2a$10$...', 1);

INSERT INTO role (name) VALUES
('ROLE_EMPLOYEE'),
('ROLE_MANAGER'),
('ROLE_ADMIN');

INSERT INTO users_roles (user_id, role_id) VALUES
(1, 1),   -- john: EMPLOYEE
(2, 1), (2, 2), -- mary: EMPLOYEE, MANAGER
(3, 1), (3, 2), (3, 3); -- susan: EMPLOYEE, MANAGER, ADMIN
```

---

## 🧪 Testing the Application

1. **Create the database and tables** (either let Hibernate create them with `ddl-auto=create-drop` or execute the SQL above).
2. **Insert sample users** with bcrypt‑encoded passwords.
3. **Run the application**:
   ```bash
   ./mvnw spring-boot:run
   ```
4. **Access** [http://localhost:8080/](http://localhost:8080/) – you'll be redirected to the custom login page (`/showMyLoginPage`).
5. **Log in** with:
    - `john` / `test123` (EMPLOYEE only)
    - `mary` / `test123` (EMPLOYEE + MANAGER)
    - `susan` / `test123` (EMPLOYEE + MANAGER + ADMIN)
6. Verify role‑based access:
    - `john` cannot access `/leaders` or `/systems`.
    - `mary` can access `/leaders` but not `/systems`.
    - `susan` can access all.

Check the console for JPA SQL logs (if `spring.jpa.show-sql=true`).

---

## 📚 Key Concepts Demonstrated

| Concept                          | Implementation                                                                 |
|----------------------------------|--------------------------------------------------------------------------------|
| ✅ **JPA Entities**               | `User` and `Role` with `@ManyToMany` mapping                                  |
| ✅ **DAO Pattern with JPA**       | `EntityManager` in `@Repository` classes                                      |
| ✅ **Custom `UserDetailsService`** | `UserServiceImpl` loads user from database and maps roles                     |
| ✅ **`DaoAuthenticationProvider`** | Integrates custom service and bcrypt encoder                                   |
| ✅ **bcrypt Password Encoding**    | `BCryptPasswordEncoder` bean                                                   |
| ✅ **Role‑Based Authorization**    | URL security with `hasRole()` in `SecurityFilterChain`                        |
| ✅ **Custom Login Page**           | `/showMyLoginPage` with error/logout messages                                 |
| ✅ **Access Denied Handling**      | Custom `/access-denied` page                                                  |
| ✅ **Separation of Concerns**      | Clear layers: entity, DAO, service, security, controller                     |

---

## 🔜 Next Steps

- 🧪 **Add registration functionality** to create new users (with password encoding).
- 🔄 **Use Spring Data JPA repositories** (`JpaRepository`) instead of manual DAO implementations.
- 🌐 **Internationalize** login and error messages.
- 🛡️ **Method‑level security** with `@PreAuthorize`.
- 📈 **Switch to a production‑grade connection pool** (HikariCP is already used by Spring Boot).

---

## 📖 References

- [Spring Security – Custom Authentication Provider](https://docs.spring.io/spring-security/reference/servlet/authentication/passwords/dao-authentication-provider.html)
- [Spring Data JPA](https://spring.io/projects/spring-data-jpa)
- [BCrypt Password Encoding](https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html#authentication-password-storage-bcrypt)
- [Thymeleaf + Spring Security](https://www.thymeleaf.org/doc/tutorials/3.1/thymeleafspring.html#integrating-thymeleaf-with-spring-security)

---

**Happy Secure Coding with JPA & bcrypt!** 🔒🗃️  
If you found this project helpful, please ⭐ it on GitHub!