# Aurameter y Firebase

La app usa el proyecto de Mel `aurameter-c0739`, con Firestore Standard en Madrid. Las cuatro cuentas de Authentication son `amelero`, `sergio`, `muriel` e `ivan`, con su correo técnico `usuario@aurameter.invalid`. La interfaz pide el PIN acordado y el cliente forma la contraseña técnica con usuario en minúsculas, guion y PIN.

## Reglas y datos

`firestore.rules` contiene las reglas publicadas. El Top y los perfiles se consultan únicamente con los cuatro UID autorizados. Cada jugador actualiza su propio saldo y su ubicación.

Social usa `amistades/{parId}` con participantes, emisor, destinatario y estado. Solo el destinatario acepta una solicitud. Los equipos se guardan en `grupos/{id}` y solo sus miembros pueden consultarlos. El chat general es `chats/general/mensajes`. Los privados requieren una amistad aceptada y los chats de equipo requieren pertenecer al grupo.

## Retos y premios

`configuracion/retos.catalogoJson` es un texto JSON con siete objetos de la forma `{"id":"reto_ruleta","titulo":"Gira la ruleta 1 vez","recompensa":50}`. La app valida los identificadores conocidos, los títulos y los premios. Si falla la descarga, utiliza el catálogo de respaldo. Se muestran tres retos, rotados a medianoche de Madrid. La caché de Firestore conserva las descargas anteriores.

Los premios pendientes se guardan en preferencias privadas por UID antes de enviarse. Se reintentan al volver a abrir el menú y durante la sesión. Cada premio se registra en `jugadores/{uid}/recompensas/{id}` dentro de la misma transacción que incrementa el saldo. El ID de un reto incluye día e identificador. El bonus comprueba los tres recibos del día. Un reintento encuentra el recibo existente y no vuelve a sumar Aura.

El progreso del usuario se restaura desde sus recibos de Firebase al abrir el menú. El invitado conserva únicamente progreso local. El historial de Aura sigue en SQLite por usuario. El cálculo de premios permanece en el cliente, como demo del equipo.

## Mapa de Top España

El mapa usa Leaflet y cartografía de OpenStreetMap. El botón Actualizar mi ubicación pide permiso y obtiene una posición actual con la pantalla abierta. Guarda `latitud`, `longitud` y `ubicacionActualizada` en el perfil propio. Muestra la última posición compartida, el nombre y el Aura. Las posiciones se sincronizan con el ranking. Las cuentas que no hayan compartido ubicación aparecen como pendientes.

## Android y logo

La versión mínima es Android 8 (API 26). El APK se genera con el SDK 37. Los archivos generados se guardan fuera de OneDrive.

El logo PNG está incluido y tiene configurada su URL en la rama `melero` de GitHub. El PNG fue publicado con la autorización específica del usuario en el commit f26ad39. La URL responde correctamente y se conserva el PNG incluido para trabajar sin conexión.
