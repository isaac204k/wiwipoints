# Waypoints — Fabric, Minecraft 26.4.x

Teclas (se cambian en Controles > Waypoints):
- **I** — abrir el menú (pulsa I otra vez para cerrarlo)
- **B** — crear un waypoint donde estás

## Qué incluye
- Menú con lista, búsqueda, filtro por dimensión, doble clic para editar, duplicar, eliminar (con confirmación) y mostrar/ocultar.
- Editor: nombre, X/Y/Z, dimensión, 16 colores, icono (catálogo de objetos con buscador) y visibilidad.
- Etiquetas en pantalla con nombre, distancia, marcador o icono (opción de mostrar el nombre solo al mirar).
- Panel de waypoints cercanos con flecha de dirección; se puede mover arrastrándolo.
- Avisos: al crear, al llegar a un waypoint y al morir (waypoint de muerte automático).
- Ajustes: escala, opacidad, orden, distancia máxima, filas del panel y más.
- Datos por mundo/servidor en `config/waypoints.json` (con copia `.bak` y autoguardado).
- Idiomas: español e inglés.

## Compilar (JDK 25)
    ./gradlew build        # el .jar queda en build/libs/ (usa el que NO termina en -sources)
    ./gradlew runClient    # probar el juego con el mod
(En Windows: `gradlew.bat build`.)
