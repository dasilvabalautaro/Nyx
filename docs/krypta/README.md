# Documentos de diseño de Krypta (copia de referencia)

Copiados **tal cual, sin rebrandear**, de `upstream/main` de Krypta. Primero de `a310ced` (24 sep
2026), al portar a Nyx el doble ratchet y el buzón ciego. Refrescados de `0c054eb` (12 oct 2026) al
portar lo que salió de la auditoría interna: el protocolo v4, el rediseño del linaje, la fase 1 y
sus modelos formales (`AUDITORIA-interna-2026-10-11.md` y `formal/` se añadieron entonces). El 14 dic
2026, al portar `8fbc5ac` y `913d8f8`, se añadió `AUDITORIA-2026-10-12.md` (arquitectura y código,
O-1…O-11) y se refrescaron `ESPECIFICACION-protocolo.md` y `security-model.md`. El código portado los cita (`Ratchet.kt`,
`RatchetSessions.kt`, `ChatService.kt`, `CallService.kt`…) para explicar **por qué** es como
es, y sin ellos esas referencias no llevaban a ninguna parte.

Describen **Krypta**: sus nodos (Dallas, São Paulo), su revisión externa (OTF), su operador y
sus fechas. Lo que vale para Nyx es el **protocolo** —ratchet, épocas, relleno, reengache,
etiquetas del buzón— porque el código es el mismo. Lo que difiere en Nyx está en los mensajes de
commit con `Ported-from-Krypta` y en [../SYNC-KRYPTA.md](../SYNC-KRYPTA.md); lo más importante:

- En Nyx el bloqueo vive en `blocked_peers`, no en `contacts.blocked`; por eso el O-3 de la
  auditoría del 12 oct (escribir una columna cada vez) aquí cubre verificar y el anuncio, no bloquear.
- La base de Nyx llega a v9 por su propio camino (v5 con `likes`/`blocked_peers`, v6 sin
  `sharedSecret`); las migraciones 6→7→8→9 son las mismas sentencias que en Krypta.
- Los likes (sobre `L`) **no** van por el ratchet: van a desconocidos, sin sesión, con la
  clave estática del ECDH de identidades. Una cita (`Y`) nunca puede envolver un `L`.
- El wake v2 del nodo también avisa por PeerID, o un like no despertaría al móvil.
- La base de Nyx también pasa a **v10** con la misma `MIGRATION_9_10` (huellas de la época 0 sin
  poda); sus esquemas exportados son los de Nyx, no los de Krypta.
- Las etiquetas `info` de HKDF llevan el prefijo de Nyx (`nyx-rtc-…`, `nyx-msg-key-v1`). Los
  documentos y los modelos de `formal/` dicen `krypta-…`, porque describen Krypta: el protocolo es el
  mismo con otro prefijo, y Nyx no habla con Krypta.
- El protocolo v4 y el relevo del linaje valen para los chats. Los likes no pasan por ninguno de los
  dos.

No se actualizan desde aquí: si Krypta los cambia, se vuelven a copiar al portar.

**Excepción**: [HISTORIA-CLAUDE-krypta.md](HISTORIA-CLAUDE-krypta.md) no viene de upstream. Es la
sección "What Krypta is" que el `CLAUDE.md` **de Nyx** heredó con el fork y que el pase 6.1 del
plan (5 oct 2026) sacó de allí: la crónica de cómo se construyó la maquinaria, archivada tal
cual.
