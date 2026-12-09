# Cambios en la web (proyecto website)

## 1. Archivos nuevos
Copia estas rutas dentro del proyecto de la web, respetando carpetas:
- src/main/java/com/microgames/website/entities/LoginToken.java
- src/main/java/com/microgames/website/repository/LoginTokenRepository.java
- src/main/java/com/microgames/website/services/GameLaunchService.java
- src/main/java/com/microgames/website/controllers/GameLaunchController.java

## 2. application.properties: añade al final
```
# URL pública del juego (sin barra final)
game.url=${GAME_URL:http://localhost:8081/game}
```

## 3. index.html: botón "Jugar"
En `<html>` añade el espacio de nombres:
`xmlns:sec="http://www.thymeleaf.org/extras/spring-security"`

Y sustituye `PlaceHolder: Dashboard` dentro de `<main>` por (o añade):
```html
<div sec:authorize="isAuthenticated()">
    <form th:action="@{/play}" method="post">
        <button type="submit" class="btn" style="background-color:#38BDF8; color:#0F172A; font-weight:bold;">
            Jugar Fallen Empire
        </button>
    </form>
</div>
<div sec:authorize="isAnonymous()">
    <a th:href="@{/login}">Inicia sesión para jugar</a>
</div>
```

No hace falta tocar SecurityConfig: `/play` ya exige sesión (`anyRequest().authenticated()`)
y `ProfileCompletionFilter` obliga a completar el perfil antes de llegar a él.
