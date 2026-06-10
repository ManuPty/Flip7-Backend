# Flip7 Backend API

Backend del juego Flip7 desarrollado con Java y Spring Boot. Este proyecto implementa la lógica completa del juego, gestión de partidas, jugadores, rondas y puntuaciones mediante una arquitectura desacoplada y mantenible basada en capas.

El sistema expone una API REST que puede integrarse fácilmente con aplicaciones frontend desarrolladas en React, Angular, Vue u otras tecnologías.

---

# Características

- Gestión de partidas
- Administración de jugadores humanos y bots
- Motor de reglas del juego Flip7
- Cálculo automático de puntuaciones
- Historial de rondas y resultados
- API REST estructurada
- Arquitectura limpia por capas
- Manejo global de excepciones
- Pruebas unitarias y de integración

---

# Arquitectura

El proyecto sigue una arquitectura por capas enfocada en separación de responsabilidades y mantenibilidad:

```text
controller → service → repository → model
```

## Estructura del Proyecto

```text
src/main/java/com/flip7/
│
├── controller/        # Endpoints REST
├── service/           # Lógica de negocio
├── repository/        # Acceso y persistencia de datos
├── model/             # Entidades del dominio
├── dto/               # Objetos de transferencia de datos
├── exception/         # Manejo de excepciones personalizadas
├── config/            # Configuraciones generales
```

---

# Componentes Principales

## GameController

Responsable de exponer los endpoints REST y gestionar las solicitudes HTTP provenientes del cliente.

## GameService

Contiene la lógica central del juego:

- Flujo de partidas
- Validación de reglas
- Gestión de turnos
- Cálculo de puntuaciones

## DeckService

Encargado de la administración del mazo de cartas:

- Inicialización del mazo
- Mezcla de cartas
- Extracción de cartas

## BotStrategy

Implementa la lógica de decisión de jugadores automatizados.

---

# Modelos del Dominio

## Game

Representa el estado general de una partida.

## Player

Entidad correspondiente a los jugadores humanos o bots.

## Card

Modelo de cartas utilizadas en el juego.

## RoundScore

Registro de puntuaciones por ronda.

---

# DTOs

Los DTOs se utilizan para desacoplar la capa de presentación de las entidades internas del sistema, evitando exponer directamente los modelos del dominio.

Esto facilita:

- Validaciones
- Seguridad
- Escalabilidad
- Mantenibilidad del API

---

# Manejo de Errores

El proyecto implementa un sistema centralizado de manejo de excepciones mediante:

```text
GlobalExceptionHandler
```

## Excepciones Personalizadas

- `GameNotFoundException`
- `InvalidActionException`

Las respuestas de error mantienen una estructura consistente para facilitar la integración con clientes frontend.

---

# Endpoints Principales

| Método | Endpoint | Descripción |
|---|---|---|
| POST | `/games` | Crear una nueva partida |
| GET | `/games/{id}` | Obtener estado de una partida |
| POST | `/games/{id}/action` | Ejecutar acción de juego |
| GET | `/games/{id}/history` | Obtener historial de la partida |

---

# Testing

Las pruebas se encuentran en:

```text
src/test/java/com/flip7/
```

## Tipos de Pruebas

### Unitarias

Validan componentes individuales del sistema:

- `GameServiceTest`
- `DeckServiceTest`

### Integración

Validan el comportamiento completo de la API:

- `GameControllerIntegrationTest`

---

# Tecnologías Utilizadas

- Java 17
- Spring Boot
- Maven
- JUnit
- Spring Web

---

# Requisitos

Antes de ejecutar el proyecto, asegúrate de tener instalado:

- Java 17 o superior
- Maven

Verificación:

```bash
java -version
mvn -version
```

---

# Instalación y Ejecución

## Clonar el Repositorio

```bash
git clone <repo-url>
cd flip7-v2
```

## Compilar el Proyecto

```bash
mvn clean install
```

## Ejecutar la Aplicación

```bash
mvn spring-boot:run
```

---

# Acceso

Por defecto, la aplicación se ejecuta en:

```text
http://localhost:8080
```

---

# Configuración

Las configuraciones principales se encuentran en:

```text
src/main/resources/application.properties
```

Desde este archivo es posible configurar:

- Puerto del servidor
- Logs
- Variables de entorno
- Configuración de ejecución

---

# Configuración CORS

La configuración CORS está centralizada en:

```text
config/CorsConfig.java
```

Esto permite la integración con aplicaciones frontend externas.

---

# Buenas Prácticas Aplicadas

- Separación de responsabilidades
- Arquitectura modular
- Uso de DTOs
- Manejo centralizado de excepciones
- Testing automatizado
- Código mantenible y escalable

---

# Mejoras Futuras

Algunas mejoras planificadas para futuras versiones:

- Persistencia con PostgreSQL y JPA/Hibernate
- Autenticación y autorización con JWT
- WebSockets para partidas en tiempo real
- Documentación automática con Swagger/OpenAPI
- Dockerización del proyecto
- Sistema de ranking de jugadores

---

# Autor

Proyecto desarrollado como implementación backend del juego Flip7 utilizando Spring Boot y arquitectura por capas.

---

# Licencia

Proyecto de uso educativo y personal.
