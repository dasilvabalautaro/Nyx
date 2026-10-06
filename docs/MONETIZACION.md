# Nyx — monetización

> Decidido el **5 oct 2026** (plan 6.5). Documento de diseño: no hay código de pagos en la app,
> y este documento dice por qué y qué vendría después. Las reglas de Play en las que se apoya
> están en [NYX-POLITICA-CONTENIDO.md](NYX-POLITICA-CONTENIDO.md); conviene revisar las cifras
> y políticas citadas en Play Console antes de implementar nada, porque cambian.

## Decisión

1. **La primera versión sale sin monetización.** Ni compras, ni suscripciones, ni anuncios, ni
   propinas.
2. **Siguiente paso, cuando haya usuarios: "Apoya a Nyx"** con Google Play Billing: un aporte
   voluntario (único o mensual) que no desbloquea nada esencial, con extras cosméticos como
   agradecimiento (temas, estilos de rostro, una insignia).
3. **Descartado**: cobrar por funciones de red (visibilidad, categorías, más "me interesa"),
   cobrar por ver quién te dio "Me interesa", y la dirección de propina en la tarjeta del
   tablón (`tipAddress`).

## No negociables

Valen para cualquier versión futura:

- **Sin anuncios** y sin SDK de terceros que los sirvan o midan.
- **Nunca se cobra por seguridad**: cifrado, bloquear, denunciar, verificar identidad y la
  copia de seguridad son gratis para siempre.
- **Lo que hace funcionar el producto es gratis**: publicar en el tablón, mirarlo, dar "Me
  interesa", el match, el chat y las llamadas.
- **Sin mecánicas de presión**: ni rachas, ni escasez artificial, ni contadores que empujen a
  insistir con quien no ha respondido, ni ventajas pagadas para llegar a alguien.
- **Pagar no te identifica ante la red.** Una compra no se asocia a tu PeerID fuera de tu
  teléfono.

## Por qué así

### El diseño sin cuentas limita qué se puede vender

Nyx no tiene cuentas ni servidor que sepa quién eres. Una compra de Play queda ligada a la
**cuenta de Google** de esa persona, no a su PeerID, y solo la app de ese teléfono sabe que
pagó. Por eso:

- **Lo que se cumple dentro del teléfono es vendible**: temas, estilos de rostro, una insignia.
  La app lo desbloquea en local. Alguien con conocimientos podría saltárselo, pero para un
  extra de agradecimiento no importa.
- **Lo que tendría que cumplir el nodo no lo es** sin romper el diseño: para dar más
  visibilidad o más "me interesa" a quien paga, el nodo tendría que saber qué PeerID pagó.
  Eso pide un servidor que valide compras y las ate a una identidad, que es exactamente el
  vínculo persona↔identidad que Nyx evita, y un servicio más que mantener y asegurar.

### Ideas del plan original, una por una

| Idea | Decisión | Motivo |
|---|---|---|
| Ver quién te dio "Me interesa" | Descartada | El dato ya llega a tu teléfono y la tarjeta lo muestra ("Le interesas · corresponder"). Cobrarlo sería esconder lo que ya está, y es la mecánica más criticada de las apps de citas: hace pagar por ansiedad. Además es parte de la regla de doble consentimiento, que tiene que entenderse sin pagar |
| Más visibilidad o categorías | Descartada | Necesita servidor e identidad (arriba), y premiar visibilidad pagada choca con la política de contenido generado por usuarios, que pide que la monetización no favorezca el spam |
| Archivos o notas de voz más grandes | Descartada | El límite real lo ponen las cuotas del buzón del nodo, iguales para todos |
| Temas, estilos de rostro, insignia | Para "Apoya a Nyx" | Locales, no tocan la seguridad ni a otros usuarios, y Play Billing los cubre |
| Propina en la tarjeta (`tipAddress`) | Descartada | Ver abajo |

### Por qué no la propina en la tarjeta

Los pagos entre usuarios quedan fuera de Play Billing, así que en papel no infringía la
política de pagos. El problema es dónde está:

- **Riesgo de política.** En una app de citas, una dirección de pago en un perfil público se
  lee como "págame". Un revisor puede encuadrarla como **citas compensadas** (*sugar dating*),
  prohibidas en Play sin excepción, que es justo la reputación de la que la Fase 0 quiso
  apartar a Nyx.
- **Riesgo para los usuarios.** La estafa romántica consiste en ganarse la confianza de alguien
  y acabar pidiéndole dinero. Un campo pensado para pedir dinero, en el sitio donde se conoce
  a desconocidos, se lo pone fácil al estafador.

**Estado del campo: cerrado el 6 oct 2026** (plan 4.18). Ya no existe en el modelo
(`BoardCard`) ni en el perfil (`MyProfilePrefs`), así que la app no tiene forma de publicarlo
ni de mostrarlo. Su línea se queda en el formato `P1` para no romper las tarjetas ya
publicadas: al escribir va siempre vacía y al leer se consume y se tira, rellene lo que rellene
otro cliente. Dos tests de `BoardCardTest` lo fijan (falsificado a mano: escribir algo en el
hueco hace fallar el primero). Una build anterior pudo guardar la clave
`profile_tip_address`; se borra al cargar el perfil.

## Qué hará falta para "Apoya a Nyx"

Cuando se decida hacerlo:

1. **Perfil de pagos en Play Console.** Bolivia admite cuentas de comerciante desde 2015;
   comprobar en Console cómo se cobra.
2. **Comisión**: del orden del **15 %** efectivo sobre el primer millón anual (desde el 30 jun
   2026, 10 % de servicio + 5 % de procesamiento, empezando por EE. UU., Reino Unido y el EEE;
   confirmar la tarifa para Latinoamérica en Console).
3. **Google Play Billing Library** en `:app` y productos dados de alta en Console. Sin
   servidor: el desbloqueo se decide en el teléfono a partir de las compras que devuelve Play.
4. **Formulario de seguridad de los datos**: declarar lo que corresponda al historial de compras,
   y añadirlo a la [política de privacidad](politica-privacidad.html) (hoy dice que no hay
   pagos).
5. **Ficha y textos**: dejar claro que es un aporte voluntario y que no da ventajas sobre otros
   usuarios.

## Coste que hay que cubrir

Dos VPS pequeños (Vultr São Paulo e InterServer Secaucus) y el **tráfico del relay**, que es lo
único que crece de forma imprevisible (videollamadas sin conexión directa). La alerta de tráfico
de salida pendiente en el plan (1.19) existe por eso. Con pocos usuarios el coste es pequeño;
"Apoya a Nyx" se plantea para cubrirlo, no como negocio.
