# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

> ## ⚠️ This repo is **Nyx** now, not Krypta (14 Aug 2026)
>
> **Phase 1 of [docs/PLAN-NYX.md](docs/PLAN-NYX.md) is done**: this repository was forked from
> Krypta and rebranded to **Nyx**, an 18+ dating/relationships app that keeps Krypta's entire
> security and transport stack. **Krypta is not dead and is not superseded** — it stays in
> production and in development in its own repo; Nyx is a sibling project with its own
> resources. Read [docs/PLAN-NYX.md](docs/PLAN-NYX.md) and
> [docs/NYX-POLITICA-CONTENIDO.md](docs/NYX-POLITICA-CONTENIDO.md) before working here.
>
> **What the rebrand changed** — package `chat.neto.krypta` → `chat.neto.nyx` across all 5
> modules; `applicationId` `chat.neto.nyx` (so Nyx installs *alongside* Krypta, verified on the
> TECNO), `versionCode` 1 / `versionName` 1.0; libp2p protocol IDs `/krypta/*` → `/nyx/*` in
> both `bridge.go` and the node — **the two networks cannot talk to each other, by design**;
> AAR is now `libs/nyx-p2p.aar` with `-javapkg=chat.neto.nyx` (page alignment re-verified at
> `0x4000`); HKDF domain separators `krypta-*` → `nyx-*`; storage ids `nyx_settings` /
> `nyx_identity` / `nyx.db` / `nyx_files`; identity-backup magic `KRBK1` → `NYXB1` (it is the
> GCM **AAD**) and extension `.krbk` → `.nybk`; `infra/node` → `infra/nyx-node`;
> `infra/fdroid-repo` deleted (Nyx ships **only** through Play).
>
> **Nyx has its own infra node since 14 Aug 2026** — `nyx-node-saopaulo`, Vultr São Paulo,
> `216.238.104.36`, Ubuntu 24.04, PeerID `12D3KooWAyAVyXAdPnj4NScf2PU4iV45j1skg1B2u9gswUpfziY3`,
> deployed with `infra/nyx-node/deploy-vps.sh` (systemd, user `nyx`, state in `/var/lib/nyx`,
> 4001 tcp+udp + 8081 ws). It is the **single line** of `Libp2pNode.DEFAULT_BOOTSTRAP`, as
> `/dns4/nyx.neto.chat/tcp/4001/p2p/<PeerID>` — **direct TCP, no proxy** (p50 ≈ 105 ms from La
> Paz), validated before being pinned with the mailbox/round-trip/wake/ping live probes, over
> both the IP and the name. It goes **by name, not by IP literal**, because the multiaddr ships
> compiled into every installed APK: with a literal, moving the box would strand the whole fleet
> (no mailbox, no wake, no relay) until a new Play release propagated; by name it's a DNS record.
> This costs no security — that comes from the `/p2p/<PeerID>`, so a hijacked name fails the
> Noise handshake. The `A` record must stay **proxy-off (grey cloud)**: Cloudflare's proxy only
> speaks HTTP and would both hand out its own IPs and break TCP+Noise on 4001.
> `DEFAULT_BOOTSTRAP` had been
> deliberately empty until then: it held Krypta's VPS as a raw `/ip4/216.128.169.83/...`
> literal, which no brand substitution touches — left alone, Nyx phones would have joined
> Krypta's production infrastructure. Day-to-day runbook:
> [infra/nyx-node/OPERACION.md](infra/nyx-node/OPERACION.md). **One node = single point of
> failure** for mailbox, wake and relay — still a blocker before opening to the public, not
> before developing (plan task 1.18; the client already does mailbox failover, fetch-all and
> one wake stream per node, so it costs a box, not code).
>
> **The relay has finite caps since 16 Aug 2026** (plan 1.12c) — `WithInfiniteLimits()` →
> `WithResources(...)` in [infra/nyx-node/relay.go](infra/nyx-node/relay.go), sized from the
> real measured throughput taken **per direction** (which is how `RelayLimit.Data` counts it):
> **1 GiB per direction per circuit** ≈ 4.5 h of continuous video (225 MB/h) or ~24 h of voice
> (43 MB/h), plus a **6 h** circuit lifetime — 8192× go-libp2p's 128 KiB default, the one that
> killed calls at ~20 s, and still finite. Both tunable without recompiling (`-relaydata`,
> `-relayduration`), and the node **prints its caps at startup**. Non-obvious finding while
> sizing: go-libp2p's **per-IP (8) and per-ASN (32)** reservation caps assume one public IP per
> user, but Nyx users arrive over **mobile CGNAT** — a whole carrier shares a handful of IPs and
> **one ASN**, so with the defaults the 33rd Entel/Tigo user would silently get no relay; raised
> to 32 / 512. Covered by `relay_test.go`, notably `TestRelayLimitsAppliedLive` (real relay,
> real circuit: bytes flow under the cap, the relay cuts over it — it fails under
> `WithInfiniteLimits`, so it actually detects the regression). What this does **not** do:
> relayv2 has no aggregate traffic limit, so a reconnecting abuser keeps consuming; the real
> backstop is a Vultr egress alert (still pending, plan 1.19). **Deployed to production on
> 21 Aug 2026** — the box now boots printing `Relay v2 topes: 1024 MiB/dirección/circuito,
> 6h0m0s máx., 512 reservas (32 por IP, 512 por ASN), 8 circuitos por peer`, and the PeerID
> survived the redeploy (`deploy-vps.sh` never touches `node.key`). What is **not** verified
> yet is the thing the caps are for: a >5 min video call forced through the relay, which needs
> the second phone (PRUEBAS-PENDIENTES §14.5). If it cuts, `-relaydata` in the `ExecStart`
> raises the cap without recompiling.
>
> **Phase 2 (data model) is done, 16 Aug 2026.** `NyxDatabase` is at **v5**: two new tables
> that Krypta never had, both additive. **`likes`** (`peerId` PK, `sentAt`, `receivedAt`,
> `matchedAt`, `source`) holds like/match state — but the state machine itself lives in
> `:core` as **`LikeState`**, pure and Room-free, following the repo's existing idiom for
> decisions worth testing on the JVM (`ThemePreference.resolveDark`, `AppLock.shouldRelock`).
> Both devices detect mutuality independently from the two one-way likes, with no coordination
> protocol; `matchedAt` is set once and never moved. The rule the whole anti-harassment stance
> rests on — **a like you only *received* never unlocks messaging** — is `Like.canMessage` and
> is tested. **`blocked_peers`** (`peerId` PK, `blockedAt`, `reason?`) is local, unilateral and
> silent; blocking twice keeps the first date. `ChatService` gained the sibling of the
> add-yourself guard: **`addContact` rejects a blocked PeerID** — since `Contact.id` *is* the
> PeerID, a silent re-add would hand back the entire conversation (history is still in Room)
> and restart its rendezvous, undoing the block without the user asking; `deleteContact` also
> wipes the like row, or re-crossing that peer later would count as an already-closed match.
> **`MyProfilePrefs`** (`:app`, `nyx_settings`, the `ThemePreference` pattern) holds the board
> profile draft; nothing leaves the device on its own. Its API says `avatarBytes` as the plan
> asked, but the bytes go to `filesDir/nyx_profile/avatar.bin`, **not** into prefs —
> SharedPreferences rewrites the whole file on *any* `apply()`, so ~58 KiB there would mean
> rewriting the avatar every time the theme or the lock changes. Free text is sanitized **on
> save, not on publish** (it ends up on a public card): interests can't contain newlines
> because that's their persistence separator, and the age floor is a hard **18**.
> **Two migration tests, covering different things**: `MigrationSqlTest` (JVM, every
> `testDebugUnitTest`) diffs `MIGRATION_4_5`'s SQL against the exported `5.json` by handing the
> migration a dynamic-proxy `SupportSQLiteDatabase` that records `execSQL` instead of running
> it — hand-falsified by dropping one `NOT NULL`; and `MigrationTest` (`:data:connectedDebug‑
> AndroidTest`) migrates real SQLite and checks contacts/messages survive. That one is **not
> destructive** — it installs as `chat.neto.nyx.data.test` and uninstalls only itself; the
> scary warning in this file is about `:app:connectedDebugAndroidTest`. Exported schemas moved
> to **`data/src/androidTest/assets/`** because `MigrationTestHelper` reads them from the test
> APK's assets and the normal way to arrange that (`sourceSets["androidTest"].assets`) **throws
> under AGP 9.2.1** (`DefaultAndroidLibrarySourceSet_Decorated cannot be cast to
> AndroidLibrarySourceSet` — the Kotlin DSL accessor is stale for library modules). Verified on
> the TECNO: its v4 database from Phase 1 builds migrated in place on first launch, identity
> and WAN intact.
>
> **Phase 3 (board + like) — the machinery is done, 16 Aug 2026; the UI is Phase 4.**
> **Node** (`infra/nyx-node/board.go`): `/nyx/board/{publish,query,delete}/1.0.0`, storage
> `boarddir/<category>/<peerId>.json` — **one live card per author per category, overwritten on
> republish**, which caps single-identity flooding without a per-author quota. Card bytes are
> **opaque to the node** (it never parses them), so the card format can evolve client-side
> alone; and unlike the mailbox the contents are **in the clear**, because being discoverable is
> the point. Two properties come free from libp2p and carry the design: the **author** is set
> from the stream identity (you cannot publish as someone else), and therefore **`delete` can
> only remove your own** — the path is built from the authenticated PeerID, never from anything
> in the request. Category is validated against `^[a-z0-9_-]{1,32}$` because **it is a directory
> name**; without that, `../../` escapes `boarddir`. TTL (`-boardttl`, 48h) is enforced **on
> read** as well as in the sweep, so it's a guarantee rather than "whatever the last sweep left".
> **Likes get their own store and quota** (`like.go`, `/nyx/like/{put,get}/1.0.0`) — this is the
> plan's most serious risk, not a nicety: publishing a card makes your PeerID public, and if
> likes shared the mailbox quota (200 msgs / 5 MiB per recipient) one abuser could fill it and
> **block delivery of your real messages**, turning the anti-harassment feature into a messaging
> DoS. `TestLikeQuotaDoesNotStarveMailbox` exhausts a victim's like tray and asserts their
> mailbox still accepts. Storage key `<to>/<from>.json` = **one live like per sender**, so
> insisting overwrites: an abuser's cost grows with identities created, not attempts made.
> **Bridge**: `PublishCard`/`QueryBoard`/`DeleteCard`/`LikePut`/`LikeFetch` + `LikeHandler` (AAR
> regenerated, 16 KB alignment re-verified at `0x4000` on all four ABIs). Multi-node policy
> differs **per operation on purpose**: publish goes to the first node that accepts (one is
> enough to be discoverable); query drains **all** and merges by author keeping the newest (else
> you get a partial view when each node holds a slice); delete goes to all and **returns an
> error if even one fails** — a partial success leaves your profile public on the node that
> failed. **`DiscoveryTopic`** = `HKDF("nyx-discover-v1", category)`, a *sibling* of
> `RendezvousService`, not an extension: the rendezvous derives from a shared secret and is
> therefore non-enumerable, while this topic is **public by design**. The HKDF adds no secrecy —
> it gives a fixed-size key from arbitrary text and **separates the namespace**, so a board topic
> can never collide with a private rendezvous (a collision would leak who you talk to; there's a
> test). **Envelope `L`** (`"L\n<ts>"`) carries no id and no body deliberately: who sent it is
> already established by the envelope's identity, and a like *is* the fact that it arrived — it's
> the only envelope accepted from strangers, so its surface stays minimal. **`LikeService`**
> (`:p2p-signaling`) exists separately from `ChatService` for a structural reason: `onReceived`
> bails with `contacts.findByPeerId(peerId) ?: return null`, and a like arrives **by definition
> from a non-contact**. No signature is needed to authenticate it — the secret comes from ECDH
> against the public key embedded in the sender's PeerID, so a valid GCM tag proves who cipher-ed
> it; an invalid tag is dropped silently. The **rate limit (5/hour per sender) runs before
> deriving the X25519**, because that — not AES-GCM — is the expensive part; secrets are LRU-cached
> per peer, and the limiter itself has a key ceiling so the anti-abuse isn't the memory leak. Ack
> contract refined: **definitively** discarded envelopes (blocked peer, broken tag, rate-limited)
> are acked so the node deletes them; only a *transient* persistence failure returns false and
> triggers redelivery — otherwise a broken envelope would be a poisoned loop replayed on every
> fetch. **The node was redeployed with all of this on 21 Aug 2026** (same binary as the relay
> caps above — one deploy closed both), so the board and like protocols now answer in
> production: startup prints `Tablón: /var/lib/nyx/board (TTL 48h0m0s, tarjeta ≤96 KiB, ≤5000
> por categoría) · Likes: /var/lib/nyx/likes (cuota propia, ≤500 pendientes)`. Until then
> `fetchLikes()` failed on every `wanLoop` cycle against production; it stays wrapped in its own
> `runCatching` so it can never disturb messaging. Confirming the recurring
> `likes: … protocol not supported` is gone from the phone's diagnostics is a device check that
> is still pending.
>
> **Phase 3b (avatar engine) is decided, 21 Aug 2026 — the machinery is in, the UI is Phase 4.**
> The `avatarface-render-kit` (from the sibling `dasilvabalautaro/Avatar` repo, ADR 0012,
> Apache-2.0) settles the plan's open A-vs-B question, and **it is neither**: it takes free text
> → structured attributes → **flat vector drawing by code**, so it keeps A's expressive input
> while having B's cost, determinism and absence of abuse surface. 256 px in **18–20 ms on the
> TECNO**, no weights, no network, nothing beyond `android.graphics`. Alternative A was killed
> **with measurements**, which is worth not re-litigating: a distilled Würstchen v2 student
> (7.5 M params) gave **4.46 s per image in INT8 producing noise** and 11 s in FP32 against a
> 5 s budget — and the decisive finding was design, not speed: the model was conditioned
> **only on the closed vocabulary's discrete attributes**, so it was an expensive blurry
> renderer of a category table. Files are split by *what needs Android, because that decides
> where it can be tested*: geometry, palette, attributes, parser and the **RF-09 adults-only
> filter** went to `:core` (`core/…/core/avatar/`) where `testDebugUnitTest` covers them on the
> JVM; only `AvatarRenderer` went to `:app` (`app/…/nyx/avatar/`). Two edits made that possible:
> `Palette` does its color math by hand instead of `android.graphics.Color`, and
> `AvatarAttributes` lost an unused `fromJson` that tied `:core` to `org.json` (a stub in JVM
> tests). Python twin, scripts and reference images live in `tools/avatar/`; docs in
> `docs/avatar/`, with [docs/avatar/INTEGRACION-NYX.md](docs/avatar/INTEGRACION-NYX.md) as the
> Nyx-specific entry point.
>
> **Added on top of the kit: `AvatarIdentity`, the avatar derived from the PeerID.** The kit
> draws whatever you *describe*, which is presentation — and a chosen avatar identifies nobody,
> since anyone can type the same description. `AvatarIdentity` (`:core`, twin in
> `tools/avatar/python/identity.py`) derives all 16 attributes from
> `SHA-256("nyx-avatar-v1" ‖ counter ‖ peerId)`, same domain-separation idiom as `SafetyNumber`
> and `DiscoveryTopic`. Its input is the PeerID and **only** the PeerID, so your face is yours
> with zero effort and cannot be forged by typing. It also **shrinks the RF-09 surface**: a face
> derived from a hash cannot request a minor or deliberately resemble a real person, so it is
> the right *default*, with text as the opt-in. **The trap to avoid in Phase 4**: this is not
> verification. Measured entropy is ~39.5 bits total, ~17 perceptual at full size and **~9 bits
> at the ~40 dp of the conversations list** — and an Ed25519 keygen costs microseconds, so
> grinding a look-alike PeerID takes under a second. `SafetyNumber` + QR (199 bits) stays the
> anti-MITM mechanism; the face catches *mistakes* (wrong PeerID pasted, wrong chat), which it
> does very well. Corollary: a **chosen** avatar must never be presented as an identity signal,
> or an attacker just types the same description — that would regress the SafetyNumber work.
> Non-obvious finding while building it: sampling the vocabulary **uniformly** produced faces
> nobody would pick (8 in 10 with glasses, colored beards) — **a curated catalogue is not a
> uniform distribution**, so the vocabularies carry weights; the entropy that buys is entropy
> that was never buying security. Two coherence rules landed the same day. **Facial hair is
> switched off for long hairstyles** — a deliberate normative call, taken at the author's request
> after first being declined, and it only touches the *derived* avatar: type it and you get it.
> **Hair/skin contrast** is the more interesting one, because the first diagnosis was wrong and
> only rendering at 40 dp showed it: `ebony`+`black` (Δ22) reads **fine** — the linework gives it
> an edge — so a uniform threshold would have **erased black hair on dark skin**, far worse than
> the defect it fixes; the real blob is `ebony`+`brown` (Δ10), plus the pale-on-pale pairs
> (`golden`+`blonde`, Δ7). Hence two thresholds (20 general, 25 when both tones are pale) over an
> **integer** luma so Kotlin and Python agree bit for bit; 15 unreadable pairs go, 7–9 hair
> colors survive per skin tone, and a test *requires* that dark-on-dark keeps appearing. Side
> effect worth knowing: filtering candidates shifts the weighted pick, so enabling the rule moved
> faces that had no contrast problem — that is what the golden test is for. Covered by
> `AvatarIdentityTest` (15) and `AvatarPromptTest` (7), including a
> **golden test whose values come from running the Python twin**, so one test pins the contract
> (domain, order, weights) *and* proves the two implementations agree; hand-falsified by
> bumping `DOMAIN`. Still open: wiring to the UI (Phase 4), `ImageCodec` compression (3b.5), a
> and the Android↔Python
> pixel comparison, which needs an **emulator** since `:app` instrumented tests are destructive.
>
> **Blocking is enforced end to end since 23 Aug 2026 (plan 4.1).** It used to exist only in
> Room and in `LikeService`: `BlockRepository.block()` had **no caller anywhere**, so a user
> could not block at all, and a blocked peer's messages and calls still came through. The
> non-obvious part is where the guard belongs — **call signals ride `C` envelopes through the
> same `ChatService.onReceived`**, so one check at the top of that method stops messages, files,
> read receipts *and* calls; it is the real funnel. `CallService.onInvite` keeps a second check
> as defense in depth (one line, `chat` was already injected) and its comment says outright that
> it is redundant today, so nobody mistakes it for the primary. Two contract details worth
> keeping: a blocked peer's envelope is **acked** (`return null`, never throw) so the node
> deletes it — returning `false` would redeliver it on every `fetch`, a poisoned loop that grows
> with each message the blocked peer sends; and a blocked invite is dropped **silently**, with no
> ring, no missed-call row and no BUSY signal, because BUSY would confirm to the caller that
> you're there. `ChatService` gained `block`/`unblock`/`observeBlocked`/`isBlocked`; blocking
> deliberately keeps the contact and the history, since reporting (4.4) needs them. Four tests,
> the three guard ones hand-falsified by deleting the guard. Not covered: it does not end a call
> already in progress — `CallService` depends on `ChatService` and not the reverse, so that falls
> to whoever calls `block` from the UI — closed the same day by 4.2/4.3.
>
> **Blocking has a UI since 23 Aug 2026 (plan 4.2/4.3).** "Bloquear" sits in the chat's ⋮ menu
> and in the conversation list's long-press menu, both behind `ConfirmDeleteDialog`, and
> `BlockedPeersScreen` (list + unblock) hangs off a new "Privacidad" card in Settings. That
> screen is not decoration: since `addContact` rejects a blocked PeerID, without it picking the
> wrong person would be unfixable from inside the app. It shows the **PeerID rather than a name**
> on purpose — a block outlives the contact (you can block someone from the board you never
> talked to, or delete the contact afterwards), so the PeerID is the only thing always present.
> It is placed **before** `showSettings` in `NyxApp`'s `when`, same reason as Help: opened from
> Settings, "back" must return to Settings. `ChatViewModel.blockContact` is where the gap 4.1
> left open gets closed — it **hangs up first if a call with that peer is in progress**, being
> the only place that sees `ChatService` and `CallService` at once; without it, blocking someone
> mid-call left you still talking to them. Verified on the TECNO through the accessibility tree
> (the chat window is FLAG_SECURE, so `screencap` is black there): both entry points show the
> action, the dialog copy is right, cancel leaves nothing blocked, and back from the blocked list
> returns to Settings.
>
> **Reporting is done end to end since 23 Aug 2026 (plan 3.13 / 4.4 / 4.4b).** This is what lets
> Nyx exist on Play: the UGC policy demands an in-app way to report and block **and** that the
> developer can act on what is reported. The chain is `ReportDraft` (`:core`) → `ReportService`
> (`:p2p-signaling`) → `SealReport`/`SendReport` (Go bridge) → `/nyx/report/1.0.0` (node) →
> `nyx-report decrypt` (operator's machine). Reports are **sealed to the operator's X25519 public
> key**, so the node stores blobs it cannot read; the private key lives in
> `~/keys/nyx-operator/operator.key` and **never touches the VPS**. Its public half is compiled
> into every APK, which is what makes losing it expensive: every past report becomes unreadable
> *and* a replacement needs a new Play release — same class of commitment as the node PeerID in
> `DEFAULT_BOOTSTRAP`. The sender's key is **ephemeral**, not their identity: with a long-term
> key, whoever holds the operator private key could also *prove* who wrote each report. What the
> node does see is **who delivered it** (libp2p stream identity, unhidable) — kept deliberately,
> since without it nothing throttles false reports. Ban list is a **text file the operator edits
> over SSH**, re-read on mtime change, enforced on publish, **on query** and in the sweep; the
> query one is what matters — without it, banning someone would not pull the card already posted
> until it expired on its own (48 h), and "the operator can act" would be an empty gesture.
> Deliberately **no fetch or admin protocol**: both would need to authenticate the operator —
> another identity, another secret, another surface that can fail open — to solve what SSH
> already solves. Three client-side rules with tests behind them: **blocking happens before
> sending and regardless of whether sending works** (the reporter wants it to stop *now*; making
> that depend on the network would leave the victim exposed exactly when they asked for help);
> the **conversation excerpt is the only exception to E2EE in the whole app**, so
> `includeExcerpt` defaults to `false` and tests assert that "no" means not one word travels,
> checked both in formatting and end-to-end on the bytes that leave; and a delivery failure
> **returns the plaintext** so the UI can offer a local export instead of letting the user
> believe someone will read it. Only text goes in the excerpt — attachments are noted as
> `[imagen]`/`[adjunto]` and their bytes stay put, both for the node's 64 KiB cap and because
> pulling a file out of E2EE deserves its own consent, not a side effect. UI lives in the chat's
> ⋮ menu and on **long-press of a received message** (not your own). Found while testing on the
> TECNO and fixed: with six reasons plus the note, the consent checkbox was the last thing
> visible on a 1600 px screen, so you could authorise and confirm **without ever seeing** the
> excerpt — ticking it now scrolls the dialog to the preview. Still open: the board-card entry
> point (needs 4.8), a node redeploy, and an off-machine backup of the operator key.
>
> **Age gate and Terms since 23 Aug 2026 (plan 4.5 / 4.5b).** `AgeGate` follows the
> `AppLock`/`ThemePreference` pattern — process state, pref in `nyx_settings`, pure decisions
> pulled out and JVM-tested (`AgeGateTest`). The 18+ self-declaration is **the first branch in
> `NyxApp`'s `when`, above even an incoming call and the app lock**, and that ordering is
> deliberate: it only ever shows on first launch, when there are no contacts and therefore no
> call to hide, so putting it first makes the reasoning trivial — no gap to argue about — instead
> of having to prove no path skips it. Declining calls `finishAndRemoveTask()`; a "just looking"
> mode of an 18+ dating app would not exist. It is **self-declaration** and says so on screen:
> without an identity backend there is nothing to verify, and dressing that up on the most
> regulated screen in the app would be the wrong lie. Terms acceptance is **versioned** —
> bumping `TERMS_VERSION` forces re-acceptance, the only way a change to what gets moderated or
> published doesn't apply behind the back of someone who agreed to something else; the check is
> `>=` so accidentally lowering the constant doesn't invalidate good acceptances across the
> installed base. **`TermsScreen` has no caller yet**: it belongs before publishing the first
> board card and the profile editor is 4.7, one line away. Deliberately not hung off first
> launch — terms accepted three weeks before you publish anything are a checkbox nobody reads.
> Verified on the TECNO: gate shows on first launch, **back exits the app rather than skipping
> it**, reopening shows it again, confirming enters, and a cold restart no longer asks.
>
> **The board UI closed the product loop on 24 Aug 2026 (plan 4.6–4.9 + 4.13–4.16): publish →
> discover → like → match → chat all work end to end against the production node.**
> **Discovery** (`BoardService` in `:p2p-signaling`, `DiscoveryViewModel`/`DiscoveryScreen` in
> `:app`): `BoardCard` lives in `:core` with **its own binary format, not JSON** — the ≤58 KiB
> avatar would grow ~35% in base64 and a 50-card query would move ~1 MiB of padding against the
> node's 96 KiB cap; and `org.json` is a stub in JVM tests, so JSON couldn't be tested where the
> format lives. Nickname is sanitized **on serialize** (the emitter may not be our client).
> **Filtering happens client-side on purpose** — the node doesn't know who is asking, and
> telling it would hand over the social graph the whole design avoids; the client drops your own
> card and blocked peers' (without the latter, a blocked person stops writing to you but you
> keep seeing their face). A card with no avatar renders the `AvatarIdentity` face, so the board
> had faces before the profile editor existed and no card ever shows a gray hole. `Vacío` and
> `Error` are separate states because they look alike and mean opposites — one is answered by
> waiting, the other by retrying. **Profile editor** (`ProfileEditorScreen`, 4.7) closed three
> waiting items: `TermsScreen` now gates the **first publish** (4.5b), `ImageCodec.compress(Bitmap)`
> (3b.5), and "remove my card" (3.12). Edits save locally on the fly; publishing is a separate
> button and the screen says so — what leaves is a snapshot, later edits don't update the board.
> Avatar starts PeerID-derived; describing one always passes `AvatarPrompt` (RF-09) before
> drawing — verified on the TECNO that "adolescente" is rejected and keeps the previous avatar
> intact. **Card actions** (4.8): the main button has **four deliberately distinct states** —
> "Me interesa", "Le has dicho que te interesa", "Le interesas · corresponder", "Match · abrir
> conversación". The third is the load-bearing one: a like *received* never opens messaging
> (`Like.canMessage`), and a card saying "you can talk" early would contradict the anti-harassment
> rule on the one screen where users learn it. State comes from the **repository**, not screen
> state, so a like landing while you browse flips the card to match without a reload. Reporting
> from the board offers **no conversation excerpt** (`allowExcerpt = false`) — you haven't talked,
> and showing the checkbox would imply more is sent than shown. Block/report **refresh the list**
> so the blocked card disappears in place. **Match flow** (4.9): the observer lives in
> `IncomingNotifier`, not a ViewModel — the closing like can arrive with the app dead, in a
> process revived only by the heartbeat alarm, and unlike a message there would be *no row to
> find later*, because the contact didn't exist yet. Closing the match **creates the contact**
> (`addContact` is idempotent on PeerID, so redelivery doesn't duplicate; a blocked peer throws —
> block wins over match). **`BoardNames`** (own prefs) saves the card's nickname when you tap
> like, because the `L` envelope deliberately carries no name and a contact called `12D3KooWAy…`
> tells you nothing; saved **before** sending so an instant match names the contact correctly.
> Its fallback name uses the **last** PeerID chars — every PeerID starts with `12D3KooW`, so
> prefix-named matches would collide. Deliberately not a `likes` column: no v6 migration for
> unverified foreign text that isn't like-domain data. **Polish from writing on the phone
> (4.13–4.16)**: `AvatarVocabulary` (`:core`) offers Spanish trait chips that compose terms the
> English-only parser actually understands (a suggestion the parser ignores is worse than none —
> `AvatarVocabularyTest` walks the whole table and caught 4 misclassified entries; **since
> 6 Oct 2026 (4.19/4.20) the chips are the only input** — the English free-text field is gone,
> one option per group, the test combines every pair of options, and `AvatarVocabulary.compose`
> applies the chosen traits **on top of the PeerID-derived face**, so what you don't choose
> stays as in your own face; the choice is persisted with the avatar); `DisplayNames` disambiguates repeated nicknames with a PeerID tail (visibility, not
> anti-spoofing — that's the safety number's job); profile caps tightened (nickname 32→20, bio
> 300→250, interests 10→5) **after looking at a full card on the phone** — the card is the hook,
> not the biography — with reader-side clamping + `…` because a stranger's card need not respect
> our caps (hostile card: ~850→~560 px), and editor counters that count what you *typed* (6/5 in
> red beats silent truncation); three editor bugs found only by typing on the device — `init()`
> nobody called meant editing one field after a restart **wiped the rest from disk** (`update`
> now calls the idempotent `init`), and sanitize-on-every-keystroke made spaces untypable and
> scrambled the interests field (fix for both: local state while typing, sanitize on persist);
> `imePadding()` added to the profile editor and Settings so the keyboard stops covering the
> focused field. **Icons closed 4.10 on 2 Sep 2026**: `NyxHeartIcon` joins the existing
> `NyxBlockIcon`/`NyxFlagIcon` and the like buttons now carry it. Phase 4 still open: the live
> two-phone end-to-end pass (4.11, PRUEBAS-PENDIENTES) — everything above was verified
> single-phone against the production node with probe cards.
>
> **Call audio went mute in one direction (2 Sep 2026) — fixed blind, retest pending.** Live
> two-phone call: the **TECNO heard nothing** while the other side heard it fine, so capture,
> encryption and transport were all working and the failure was on the TECNO's **playback**
> half. Ruled out on the device first: in-call volume was **14/15** and `c2.android.opus.decoder`
> is present. The reason there was nothing to look at is itself the first defect —
> `MediaCodecAudioEngine`'s two media threads ran inside a bare `runCatching {}`, so a decoder
> that fails to configure looks *exactly* like a normal call with no voice; the engine now takes
> a diagnostics sink (`AudioEngine.setDiagnostics`, default no-op so the JVM fakes keep
> compiling) that `CallService` wires to the in-app panel. Four plausible causes were closed at
> once, none yet confirmed as *the* one. **The `'H'` codec announcement travelled once per call**
> — it is what tells the far end which decoder to build, and `playLoop` discards audio until it
> arrives, so losing those 2 bytes muted that direction for the **whole call**; it is now
> **re-announced every ~2 s** (100 packets), which turns a lost hello into a 2 s gap. Two things
> could lose it locally: `onRemoteFrame` **dropped frames while `!running`** (it now enqueues,
> and the queue is cleared in `stop()` instead of `start()`), and `CallService.startMedia`
> launched the RX pump **before** `audio.start()`, so the window was real — the engine now starts
> first, inside the lock, and the TX `Channel(64)` buffers our own hello until its pump is
> launched. Beyond that the engine never requested **audio focus** (some OEM audio policies duck
> or drop a voice track without it) and routed hands-free through the deprecated
> `isSpeakerphoneOn`, a silent no-op on several OEMs in `MODE_IN_COMMUNICATION` — now
> `setCommunicationDevice` on API 31+, and turning the speaker *off* **clears** the device rather
> than forcing the earpiece, so a headset or a Bluetooth handsfree keeps the output. No new unit
> test: the ordering one would pass against the old code too (a single-threaded `TestScope` never
> yields between the two statements), and everything else lives behind `MediaCodec`/`AudioTrack`.
> **Both phones need the new build** — the re-announcement is emitted by the talker, not the
> listener. Retest steps and what each diagnostics line means are in PRUEBAS-PENDIENTES §15.
>
> **Visual identity is Nyx's own since 2 Sep 2026 (plan phase 5).** The teal "secure messenger"
> look is gone: primary **indigo** `#4E56AB`, secondary **plum**, tertiary **rose gold**
> `#F2B9B7`, neutrals with a faint indigo cast. The palette was **not hand-picked value by
> value**: it is Google's M3 baseline (seed `#6750A4`, HCT-generated, contrast-safe) with
> **only the hue rotated in CIELAB LCh** (primary/neutral-variant −10°, secondary +25°,
> tertiary +25°; neutrals pinned to the primary's hue at minimal chroma; error untouched),
> which preserves every L* and chroma — i.e. the property that actually carries M3's contrast
> guarantees. The generator lives in `tools/nyx-palette.py`; regenerate all roles with it
> rather than retouching individual ones. First attempt used −20° and produced plain blue, not
> indigo — the rotations were tuned by eye against candidates, then applied wholesale.
> **Launcher glyph**: crescent moon in rose gold + pale-indigo sparkle on a night-indigo
> gradient (Nyx, goddess of night); same silhouette in white replaces `ic_stat_nyx` (references
> in `NyxNotifications` unchanged — the drawable was swapped in place). The pre-rendered
> `mipmap-*/ic_launcher*.webp` files were **deleted, not regenerated**: with `minSdk 30` every
> device resolves `@mipmap/ic_launcher` to the `mipmap-anydpi-v26` adaptive XML, so the webps
> were dead bytes still showing the old teal art — verified after deleting that the icon
> renders on the TECNO's launcher. `colors.xml` window backgrounds (the pre-Compose anti-flash)
> were re-synced to the new `background` tones, the one pairing that must track `Color.kt` by
> hand. `AvatarColors` keeps its 8 identity hues except the ex-brand teal slot, now deep
> violet — pre-release, so re-coloring existing contacts' avatars is free now and not later.
> **Help rewritten for the dating product (5.6b)**: new "Conocer gente" category (how discovery
> works, why you can't message from the board — the double-opt-in rule, in the words users will
> learn it —, exactly what a published card exposes and for how long, why the avatar is drawn
> and not a photo), block/report/18+ answers under Privacidad, and the PeerID reframed as the
> already-know-each-other path under Mensajes. `HelpContentTest` gained a guard that **requires**
> the product topics (tablón, mutual interest, block, report, avatar, 18+) so the FAQ can't
> silently regress to messenger-only. 5.2/5.6 were already covered by the Phase-1 sed
> (`NyxTheme`, `app_name`) — verified, no visible "Krypta" literals remain in Compose. Verified
> live on the TECNO: dark and light repaints (forced via `cmd uimode night`), status-bar icon
> contrast in both, the new launcher icon side by side with Krypta's, and the new Help content
> rendering. Still open in phase 5: only the optional 5.7 (empty-state/match-celebration art).
>
> **Nyx has a second infra node since 2 Sep 2026 (plan 1.18) — the single point of failure is
> gone.** `nyx-node-secaucus`, **InterServer, Secaucus NJ**, `162.35.191.18`, Ubuntu 24.04.4,
> 1 vCPU / 1.9 GB, PeerID `12D3KooWBCxhFMH5HjSWArXNXkhbWkD2JXkv1U1L4pVGgJWGYBpk`, reached as
> `/dns4/nyx2.neto.chat/tcp/4001/...` — **second line** of `DEFAULT_BOOTSTRAP`, and the order is
> the routing policy, not a preference: `MailboxPut`, `LikePut`, `PublishCard` and `SendReport`
> deposit **in the first node that accepts**, while `MailboxFetch` drains all and `StartWake`
> keeps one stream per node. A different provider **and** continent on purpose — sharing a hall
> with São Paulo would cover a process crash, not a datacenter outage, which is the failure that
> matters. **The region turned out far better than feared**: p50 = 135 ms / p95 = 142 ms from La
> Paz, 0 loss — only ~30 ms worse than São Paulo, so a call landing on that relay barely
> degrades; the worry was that New Jersey would make it useless for voice. All four probes
> passed **by IP and by name** before it was pinned. Order of operations on the box was the
> load-bearing part: public key installed → **proven with `BatchMode=yes`** (which forbids the
> password prompt, so it cannot pass by accident) → only then `PasswordAuthentication no` +
> `PermitRootLogin prohibit-password`, in a `00-`prefixed drop-in because **sshd takes the
> first value obtained** and the `Include` sits above the main file's `PasswordAuthentication
> yes`. The `node.key` backup is **verified, not just copied** — same SHA-256 as the box *and*
> it derives that node's real PeerID, which is what `infra/nyx-node/cmd/peerid-check` was added
> for: there had been a backup since August with no way to check it was the right one. Two
> things a reader must know. The first was found the same day and closed: the primary had
> booted 21 Aug **without `report.go`**, so reports were landing only on Secaucus (the client
> tried São Paulo, got the protocol refused, fell through) — **and the moderation tooling asked
> only São Paulo**, so `status` would have said zero and the 6-hourly notifier would never have
> fired. A report stored, and nobody ever told. That is the failure mode the second node
> introduced: with one box, where a report was kept and where you looked were the same place.
> Fixed by redeploying the primary (`node.key` untouched, same PeerID, ~1 s of downtime) **and**
> by making `nyx-report` and `aviso/comprobar-denuncias.sh` work over **every** box — `status`
> now shows the per-node breakdown, an unreachable box prints `?` rather than counting as zero,
> and `ban`/`unban` write everywhere and shout when a box is missed. The second is **`banned.txt`
> is per box**: a node that refuses a banned publisher
> answers with an error, which the client reads as "that node won't take it" and **moves to the
> next in the list** — so a ban applied on one box only is bypassed by the stock client with no
> effort, and since `QueryBoard` merges every node, the card stays visible to everyone. That is
> why `ban` writing to every box is a correctness fix and not a convenience. The day-to-day is in
> [infra/nyx-node/OPERACION.md](infra/nyx-node/OPERACION.md). **Failover verified on 5 Oct 2026**:
> with the primary stopped for 74 s, the round-trip probe over the two-line bootstrap list went
> through Secaucus, and the app cold-started connected (DHT, relay reservation and wake on
> Secaucus). Still open: the same with a real message between two phones (PRUEBAS-PENDIENTES §6).
>
> **Facial hair drew something other than what you asked for (2 sep 2026, plan 4.17).** The
> defect was inherited from the kit, so it was in `AvatarRenderer.kt` **and** its Python twin:
> `drawMustache` ran for every `facialHair != "none"`, so **"goatee" returned goatee *plus*
> mustache** — a different style altogether — and the mustache box reached `MOUTH_Y - 22` = 164,
> **above `NOSE_BOTTOM` (170)**, so it covered the nose and the mouth with one black slab. Two
> more: the goatee started at `MOUTH_Y - 2` with a half-width of 21, wrapping around the mouth
> down to the chin edge (a chinstrap, not a goatee); and stubble climbed to 150 — short beard is
> 146 — at a 0.45 skin/hair mix, making it *short beard in another color* rather than a shadow.
> Fixed with the same numbers on both sides (the two must draw the same image): mustache lives
> entirely between nose and mouth, goatee is chin-only, stubble sits at 162 and 0.30, and the
> beard's inner edge is per-style instead of `top + 20`. The check that there was **no drift**
> is that regenerating `tools/avatar/referencia/galeria.png` changed exactly the 4 personas with
> facial hair and no others. Note for whoever touches the drawing next:
> `identidades-derivadas.png` and `identidades-40dp.png` are **not** reproducible — their
> 24-PeerID list was never recorded — so they now lag the code on bearded faces
> (`identidades-casi-iguales.png` is the default invocation and was regenerated). Same day, in
> the profile editor: "Elegir rasgos" became a **disclosure header with a chevron** instead of a
> bare `TextButton` that read as a label, and **"Dibujar" collapses it** — the trait list is
> long enough to push the face off-screen at the exact moment you asked to see it.
>
> **Synced with Krypta on 24 Sep 2026 — 79 upstream commits triaged, see
> [docs/SYNC-KRYPTA.md](docs/SYNC-KRYPTA.md).** What landed changes how the app stores things,
> so read this before touching `:data` or the identity. The **Ed25519 identity is wrapped with
> an Android Keystore key** (`IdentityStore`, pref `ed25519_wrapped`; the plaintext copy migrates
> itself on first launch). **`NyxDatabase` is v6**: `contacts.sharedSecret` is gone
> (`MIGRATION_5_6`, our own — Krypta's v6 has no `likes`/`blocked_peers`) and the secret is
> derived on read by `RoomContactRepository` via ECDH, because the stored value alone decrypted
> the whole history. The **database is SQLCipher-encrypted**, passphrase wrapped by the Keystore
> in `nyx_db` prefs; always obtain the factory through `SqlCipher.openHelperFactory` — loading
> the native lib anywhere else is how Krypta shipped (and we briefly inherited) an app that
> started once and **crashed on every launch after**. Network: a **ConnectionGater** only lets
> contacts and nodes dial in (with a public board card your PeerID is public, and without it
> anyone could pull your IP via hole punching); mDNS is **opt-in**; the mailbox is **blind**
> (v2, weekly HKDF labels) toward contacts that announced protocol ≥ 2. **The double ratchet
> is in** (`b8dd6d0`, a three-way merge of Krypta's whole block, 76 files): per-message keys
> via DH epochs (X25519 from the Go bridge), a `V` envelope announcing each side's protocol
> (`contacts.peerProtocol`, never lowered), **DB v9** — `messages.payload` holds the envelope in
> clear *inside* the SQLCipher DB because ratchet keys are erased after use —, attachments
> encrypted at rest (`FileVault`), and a negotiated call key. Krypta's design/review docs it
> cites are copied verbatim into [docs/krypta/](docs/krypta/). **Likes never use the ratchet**
> (strangers, no session). Trap for the two-phone test (PRUEBAS §18): a pre-24-Sep build has no
> "unknown envelope" handling and would show the `V` announcement as a junk text bubble, so
> update both phones together; `RATCHET_SEND = false` is the emergency switch. Two Nyx-specific
> fixes ride on top: the wake v2 also registers the subscriber's PeerID, or **a like (and so a
> match) would not wake the phone**; and `onReceived` checks the block against the contact
> resolved by label, because a blind envelope carries no sender. Also ported: reply-to-message
> (`Y` envelope, which here may only wrap content — never an `L`), copy + tappable links, and a
> batch of delivery/node hardening. **Deployed to both boxes on 24 Sep 2026** (`check-nodes.sh`:
> both "buzón · wake · relay · vuelta · ciego ok", same PeerIDs) and **verified on the TECNO's
> real data** (same PeerID, history intact, second launch OK; PRUEBAS-PENDIENTES §17). Gotcha
> found testing: HiOS **freezes the `:data` instrumented-test process** mid-suite
> (`do_freezer_trap`); `adb shell dumpsys meminfo <pid>` thaws it.
>
> **Git remotes** (both over **SSH** — the repos are private and there are no HTTPS
> credentials on this machine; HTTPS silently fails as "Repository not found"): `origin` is
> `git@github.com:dasilvabalautaro/Nyx.git` (`main` + `feat/rebrand-nyx` pushed). Krypta is
> wired as `upstream` = `git@github.com:dasilvabalautaro/Krypta.git` with `--push no_push`, so
> a push to Krypta fails by construction (verified: it can't resolve the URL). Fixes made in
> Krypta that Nyx also needs are ported with `tools/port-from-krypta.sh` and logged in
> [docs/SYNC-KRYPTA.md](docs/SYNC-KRYPTA.md) — see the plan's "Relación con Krypta a largo
> plazo" section; the two repos share history. **Note for ports**: code hunks take the
> `Krypta`→`Nyx` substitution. Doc hunks no longer apply blindly: since 5 Oct 2026 this file's
> body, `architecture.md`, `PLAY-STORE.md`, `MANUAL.md` and the privacy policy are Nyx's own
> text, so port their *content* by hand. What is still literally Krypta's text — `docs/krypta/`,
> `PRUEBAS-HISTORICO.md` and the signaling plan (which carries a header note) — can take the
> **un-rebranded** patch.
>
> **Release signing** uses Nyx's own keystore (`~/keys/keys_apk/nyx.jks` via the git-ignored
> `keystore.properties`) — never Krypta's, which would tie both products to one Play App
> Signing key. Verified: `:app:assembleRelease -PslimAbi` signs with `CN=Arturo Silva`
> (SHA-256 `f83a8f2b…19d1`), not the debug key.
>
> **Below this box: the current-state reference for Nyx** (rewritten 5 Oct 2026, plan 6.1).
> The box above is the dated log of what changed and why; what follows is how things are
> *now*. The long Krypta-era narrative that used to sit here (July–August 2026: how the
> transport, mailbox, wake, calls, notifications and UI were built, with every gotcha found on
> the way) was moved **verbatim** to
> [docs/krypta/HISTORIA-CLAUDE-krypta.md](docs/krypta/HISTORIA-CLAUDE-krypta.md) — read it when
> you need the *why* behind a piece of inherited machinery.

## What Nyx is

An **18+ dating/relationships app for Android** (Kotlin + Jetpack Compose) built on Krypta's
decentralized, E2EE P2P transport. Two surfaces with opposite privacy regimes:

- **Conversations** (text, photos, files, voice notes, GIFs, voice/video calls) are end-to-end
  encrypted with forward secrecy (double ratchet, per contact once both sides announce
  protocol ≥ 2). Nobody but the two ends can read them — not the nodes, not the operator.
- **The board** (`tablón`) is **public and in the clear on purpose**: a card (nickname, age
  range, interests, bio, a *drawn* avatar — never a photo) lives on the nodes for ≤48 h and
  any user can see it. Publishing is opt-in and gated by the Terms.

The rule tying them together is **double opt-in**: a received like never unlocks messaging
(`Like.canMessage`); only a match does, and closing a match creates the contact. Block and
report work from every piece of content; reports reach the operator sealed to their key, and
the operator can ban a PeerID from the board — never read conversations.

No accounts, no central conversation server: identity is an Ed25519 key on the phone and the
**PeerID** is its public key. Infrastructure is **two nodes** (`infra/nyx-node`, go-libp2p) that
act as DHT bootstrap, Circuit Relay v2, E2EE mailbox, wake, board, like tray and report inbox.

**The full current architecture is [docs/architecture.md](docs/architecture.md)** — read it
before touching transport, crypto, the data layer or the dating features. Product plan and
checklist: [docs/PLAN-NYX.md](docs/PLAN-NYX.md); Play/UGC compliance:
[docs/NYX-POLITICA-CONTENIDO.md](docs/NYX-POLITICA-CONTENIDO.md) and
[docs/PLAY-STORE.md](docs/PLAY-STORE.md); inherited crypto design: [docs/krypta/](docs/krypta/).

## Module structure

```
:app            Compose UI + ViewModels: ChatViewModel (list, chat, block, report),
                CallViewModel, SettingsViewModel, DiscoveryViewModel, ProfileViewModel.
                ui/NyxApp.kt (navigation + shared components), ui/ChatScreens.kt (chat
                screen), ui/MessageBubble.kt (bubble + attachments). NyxApplication
                (@HiltAndroidApp), MainActivity
                (@AndroidEntryPoint, singleTop for notification deep-links),
                NyxForegroundService (keeps node + wake alive with the UI closed),
                IncomingNotifier (owns every user-facing alert; attached from the
                Application so it exists even in a process revived by a receiver alone),
                NyxNotifications, NotificationPrivacy, CallActionReceiver, Boot/HeartbeatReceiver,
                Media{Codec}Audio/VideoEngine, DiskFileStore + FileVault (attachments
                encrypted at rest), avatar/AvatarRenderer (the only avatar piece that needs
                android.graphics), product prefs (AgeGate, MyProfilePrefs, BoardNames,
                AppLock, ThemePreference). Screens in ui/: conversations, chat, call,
                discovery (board), profile editor, settings, blocked peers, help, lock,
                age gate + terms.
:core           Pure domain, no Android components, no DI: interfaces (ISignalingService,
                MessageCipher, KeyExchange, RatchetStore, FileStore, AudioEngine,
                CallStream, repositories) + models (Message, Contact, Like/LikeState,
                BlockedPeer, BoardCard, ReportDraft, DisplayNames) + core/avatar/ (geometry,
                palette, attributes, parser, vocabulary, the RF-09 AvatarPrompt filter and
                AvatarIdentity). Pure decision logic that deserves a JVM test lands here.
:data           Room on SQLCipher: entities/DAOs for contacts, messages, likes,
                blocked_peers, ratchet_sessions/ratchet_seen; NyxDatabase (v10), Migrations,
                Room*Repository impls, crypto/ (SqlCipher, DatabaseKey, KeystoreVault),
                DataModule (Hilt).
:native-bridge  Libp2pNode (Kotlin over the gomobile AAR), IdentityStore +
                KeystoreKeyWrapper (Ed25519 identity wrapped by the Android Keystore),
                BridgeCurve25519.
:p2p-signaling  ChatService (encrypt → persist → send / receive → open → persist) and its
                pieces, split in Krypta's 12 Oct 2026 audit: Outbox, FileTransfer,
                ReadReceipts, CapabilityNegotiator, WanLoop, ContactService (add, verify,
                block/unblock, delete), DiagnosticsLog, ProtocolGates. CallService, LikeService, BoardService,
                ReportService, Ratchet/RatchetSessions/RatchetState, MailboxLabel (blind
                mailbox), Padding, MessageEnvelope, AesGcmMessageCipher, RendezvousService,
                DiscoveryTopic, SafetyNumber, IdentityBackup/BackupManager, Hkdf,
                SignalingService (implements ISignalingService) + Hilt modules.
```

Dependency graph: `:app → :core, :data, :p2p-signaling, :native-bridge`;
`:p2p-signaling → :core, :native-bridge`; `:data → :core`; `:native-bridge → :core`.
Domain interfaces live in `:core` so implementations are swappable via Hilt. The `:core` vs
`:app` split follows **what needs Android, because that decides where it can be tested**.

## Commands

Use the Gradle wrapper (`./gradlew`).

- Build the app: `./gradlew :app:assembleDebug` (covers all modules, since `:app` depends on
  them). Slim arm64-only APK: `./gradlew :app:assembleDebug -PslimAbi` → the output is
  `app/build/outputs/apk/debug/app-arm64-v8a-debug.apk`.
- ~~Build everything: `./gradlew assembleDebug`~~ — **broken**, do not use. The aggregate target
  asks `:native-bridge` for its own `bundleDebugAar`, and AGP 9.2.1 refuses a module that
  produces an AAR while depending on a local `.aar` file
  (`api(files("libs/nyx-p2p.aar"))`). `:app:*` consumes `:native-bridge` through its jar tasks
  and is unaffected. Fixing it means a `flatDir` repo + Maven coordinates, rippling into
  `settings.gradle.kts` and `build-aar.sh` — left alone, nothing real needs it.
- Install on the device: `./gradlew :app:installDebug` (keeps app data).
- All JVM unit tests: `./gradlew testDebugUnitTest` (415 tests as of 6 Oct 2026).
- One module / one class:
  `./gradlew :p2p-signaling:testDebugUnitTest --tests "chat.neto.nyx.p2p.RendezvousServiceTest"`
- Migration tests on device: `./gradlew :data:connectedDebugAndroidTest` — **safe**: a library
  module's instrumented tests install as `chat.neto.nyx.data.test` and uninstall only that.
- App instrumented tests: `./gradlew :app:connectedDebugAndroidTest`
  — ⚠️ **DESTRUCTIVE ON THE AUTHOR'S PHONE. Ask first.** It uninstalls the app afterwards, which
  wipes the **Ed25519 identity** (new PeerID: every contact now points at a dead one), contacts,
  history and attachments. `allowBackup="false"`, so the only recovery is a `.nybk` export made
  beforehand. This wiped Krypta's identity on the TECNO on 13 Aug 2026. **Export a `.nybk`
  first, or run it on an emulator.** Target one class with
  `-Pandroid.testInstrumentationRunnerArguments.class=<FQCN>`; the uninstall happens either way.
- Lint: `./gradlew :app:lint` · Clean: `./gradlew clean`

Go (bridge and node) — needs `export PATH="/usr/local/bin:$HOME/go/bin:$PATH"`:
- Bridge tests: `cd native-bridge/libp2p && go test ./...`
- Node tests: `cd infra/nyx-node && go test ./...`
- Production health: `bash infra/nyx-node/check-nodes.sh -v` — mailbox, wake, relay (with
  finite caps), round trip and blind deposit on every node of `DEFAULT_BOOTSTRAP`; silent and
  exit 0 when all is well.
- On-demand live probes in the bridge: `TestMailboxFetchAgainstLiveNode`,
  `TestMailboxRoundTripAgainstLiveNode` (`MBX_ADDR=…`), `TestWakeAgainstLiveNode`
  (`WAKE_ADDR=…`).
- Run a local node: `cd infra/nyx-node && go run . -listen /ip4/0.0.0.0/tcp/4101`.
  Live on-device discovery against it: `adb reverse tcp:4101 tcp:4101`, then
  `NyxDiscoveryDeviceTest` with `-Pandroid.testInstrumentationRunnerArguments.{class,bootstrap,rendezvous}`
  (it self-skips without them — but it is an `:app` instrumented test, see the warning above).
- Operator alerts on this Mac: `bash infra/nyx-node/aviso/instalar.sh` installs two LaunchAgents,
  `chat.neto.nyx.denuncias` (new reports, every 6 h) and `chat.neto.nyx.nodos`
  (`vigilar-nodos.sh`, every 30 min). The latter confirms a failing node **from the other box**
  before alerting: on 6 Oct 2026 São Paulo looked dead from the Mac while the box was fine and
  the broken thing was the Starlink → Cirion → Vultr route.
- Node operation (deploy, backups, DNS, second node) is in
  [infra/nyx-node/OPERACION.md](infra/nyx-node/OPERACION.md); moderation (`nyx-report
  status|decrypt|ban|unban|log`, over **every** box) in
  [infra/nyx-node/MODERACION.md](infra/nyx-node/MODERACION.md).

Device: ADB lives at `~/Library/Android/sdk/platform-tools/adb` (not on PATH). The author's
**TECNO KM5s (Android 15, HiOS)** is usually on USB. Launch:
`adb shell am start -n chat.neto.nyx/.MainActivity`.

## Native Go bridge (`:native-bridge`)

The libp2p transport is Go (`native-bridge/libp2p/`, package `bridge`): `bridge.go` (host, DHT,
messaging, calls, mailbox v1/v2, wake, relay), `board.go` (board + likes), `report.go` (sealing
and sending reports), `gater.go`, `dial_ranker.go`, `conn_prune.go`. gomobile compiles it to an
AAR; Kotlin calls the generated `chat.neto.nyx.bridge.{Bridge, Node}` through `Libp2pNode`.

- **Toolchain:** Go 1.26.4 (Homebrew), gomobile/gobind in `~/go/bin`, NDK 26.1.10909125,
  go-libp2p **v0.48**. None of it is on PATH. **By Dec 2026 Homebrew's `go` is 1.27.4** and
  `build-aar.sh` refuses it (it prepends `/usr/local/bin`). The 1.26.4 is still in the Cellar:
  symlink it as `go1.26.4` into any dir on `PATH` and run the script with
  `GOTOOLCHAIN=go1.26.4+path` — Go switches to it without downloading anything.
- **The AAR is not in git** (~79 MB): `.gitignore` excludes `native-bridge/libs/*.aar`. A fresh
  clone must run [native-bridge/libp2p/build-aar.sh](native-bridge/libp2p/build-aar.sh) before
  the first `:app:assembleDebug`. Same for `infra/nyx-node/dist/` and the node binary.
- **Regenerate the AAR after editing any `.go`** — Gradle consumes whatever
  `libs/nyx-p2p.aar` is on disk and never rebuilds it.
- **Mandatory linker flags** (in the script): `-checklinkname=0` (go-libp2p pulls
  `wlynxg/anet`, which `//go:linkname`s `net.zoneCache`; Go ≥ 1.23 refuses it) and
  `-extldflags=-Wl,-z,max-page-size=16384` (**16 KB pages**, required by Play for
  `targetSdk` ≥ 35; NDK 26 defaults to 4 KB). Re-verify after every rebuild:
  `llvm-readelf -l <so> | grep LOAD` must end in `0x4000` on all four ABIs.
- **gomobile API constraints:** only gomobile-friendly types across the boundary (string,
  int→long, bool, []byte, structs-with-methods, error); no maps, slices of structs or
  channels; async goes through callback interfaces.
- **Streams over relayed connections need `network.WithAllowLimitedConn`** — relayed conns are
  "limited" and go-libp2p otherwise refuses to open a stream on them ("context deadline
  exceeded").
- **Never read a stream unbounded.** The inbound message stream is capped at 1 MiB
  (`io.LimitReader(s, max+1)`, the `+1` tells "exactly at the cap" from "over"); line-based
  readers use a fixed buffer + `ReadSlice`, not `ReadBytes('\n')`.

**The node** (`infra/nyx-node/`) is a separate Go module pinned to **go-libp2p v0.38 + Go
1.22** so it can still be built for the Catalina Mac; it interoperates with the v0.48 phones.
One file per service: `main.go`, `relay.go`, `mailbox.go`, `wake.go`, `board.go`, `like.go`,
`report.go`. It runs with `ForceReachabilityPublic()` — it *is* the relay. Production boxes
and their PeerIDs are in the box at the top of this file.

## Conventions and gotchas

- **Package** `chat.neto.nyx`; module namespaces `.core`, `.data`, `.nativebridge`, `.p2p`.
  Storage ids: prefs `nyx_settings` / `nyx_identity` / `nyx_db`, database `nyx.db`,
  attachments under `nyx_files/`, backup files `.nybk` (magic `NYXB1`).
- **Toolchain:** AGP 9.2.1, Kotlin 2.2.10, Gradle 9.4.1, Compose BOM `2026.02.01`,
  `compileSdk 36.1`, `minSdk 30`, `targetSdk 36`, JDK 25. Hilt 2.59.2, KSP `2.2.10-2.0.2`
  (must match Kotlin exactly), Room 2.8.4, SQLCipher 4.6.1, coroutines 1.11.0, WorkManager
  2.11.2, lifecycle 2.9.4. All versions live in
  [gradle/libs.versions.toml](gradle/libs.versions.toml) — add/upgrade there, never inline.
- **AGP 9 built-in Kotlin + KSP:** `android.disallowKotlinSourceSets=false` in
  [gradle.properties](gradle.properties) is required, or every KSP build breaks.
- **`compileSdk` ceiling:** a dependency requiring API 37 (e.g. lifecycle 2.11.0) fails
  `checkDebugAarMetadata`. Keep deps API-36-compatible or bump `compileSdk` deliberately.
- **DI = Hilt with KSP, not kapt.** `@Module`s in a `di/` package, `SingletonComponent`.
- **Async = coroutines + Flow.** No RxJava, no callbacks-as-API. But anything that must
  survive a missing collector (mailbox processing, alerts, call signals) is a **direct hook**
  (`setMailboxProcessor`, `setIncomingNotifier`), never a `SharedFlow(replay = 0)` — that
  silently drops emissions with no subscriber, which is how alerts were lost in a process
  revived only by the heartbeat alarm.
- **Room migrations, never destructive.** `NyxDatabase` v10 (since 12 Oct 2026, `MIGRATION_9_10` ported from Krypta: epoch-0 seen digests never pruned); schemas export to
  **`data/src/androidTest/assets/`** (`sourceSets["androidTest"].assets` throws under AGP 9.2.1
  for library modules). Every schema change = a `Migration` + version bump; destructive fallback
  only from v1. `MigrationSqlTest` (JVM) diffs migration SQL against the exported JSON.
- **SQLCipher:** always obtain the factory through `SqlCipher.openHelperFactory` — loading the
  native library anywhere else is how an app that started once and crashed on every later
  launch shipped (and was fixed here on 24 Sep 2026).
- **Crypto must stay correct.** HKDF domain separators are `nyx-*`; the rendezvous rotates
  daily and is non-enumerable without the shared secret; the blind-mailbox label rotates
  weekly; `DiscoveryTopic` is deliberately in a separate namespace from the rendezvous. Tests
  assert these properties — keep them green. `RatchetSessions` owns the two ratchet invariants
  (save inside the same transaction as the ratchet step; mutual exclusion per conversation).
  **Likes never use the ratchet** (strangers, no session), and a `Y` reply never wraps an `L`.
- **The single inbound funnel is `ChatService.onReceived`** — messages, files, receipts and
  call signals all pass there, so the block guard at its top covers them all. Ack contract,
  **on both paths** (mailbox and, since the 14 Dec 2026 port of Krypta `8fbc5ac`, direct over
  `/nyx/msg/1.1.0`): definitively discarded envelopes are **acked** (return `null`, never throw)
  so the node deletes them / the sender stops; only a persistence failure returns `false` and
  triggers redelivery — it must propagate, never be swallowed as "doesn't open" (O-1).
- **Blocking is `blocked_peers`, not a contact column.** Krypta's O-3 ("write one column at a
  time") covers `setVerified`/`markAnnounced` here; there is no `ContactRepository.setBlocked`.
  The pieces that filter (`CapabilityNegotiator`, `ReadReceipts`) ask `Outbox.isBlocked`; the ones
  that cut (`Outbox.requireNotBlocked`) are `suspend`.
- **Anything that is a public commitment in every installed APK** — `DEFAULT_BOOTSTRAP`'s
  PeerIDs, the operator's report public key — is expensive to lose: back up `node.key` (and
  verify it with `cmd/peerid-check`) and the operator private key off the machine.
- **Compose-only UI**, Material 3; theme in
  [app/src/main/java/chat/neto/nyx/ui/theme/](app/src/main/java/chat/neto/nyx/ui/theme/).
  Regenerate palette roles with `tools/nyx-palette.py`, never retouch one by hand;
  `colors.xml` window backgrounds must track `Color.kt` manually. Icons are local
  `ImageVector`s in `ui/NyxIcons.kt` (no `material-icons-*`). UI text is Spanish and inline in
  Kotlin (no `strings.xml` yet).
- **UI traps already paid for:** no `TooltipBox` on the mic button (it swallowed the
  press-and-hold); the mic's `Box` must stay in composition while recording or its
  `pointerInput` is cancelled and the release never sends; the chat input must be the
  `TextFieldState`-based `TextField`, the only stack that wires `commitContent` (keyboard
  GIFs/stickers); add `imePadding()` to screens with text fields.
- **Navigation is state-based in `NyxApp`** (`ui/NyxApp.kt`), age gate first, then an
  active call, then the app lock. Screens opened from Settings (Help, Blocked) sit **before**
  `showSettings` in the `when` so "back" returns to Settings.
- **`FLAG_SECURE` only on the chat screen** (`SecureScreenEffect`). The in-app capture
  (`ScreenSecurity.captureToGallery`) draws the view tree on a software `Canvas` — `PixelCopy`
  would return black.
- **Release builds run R8**; [app/proguard-rules.pro](app/proguard-rules.pro) must keep `go.**`
  and `chat.neto.nyx.bridge.**` (JNI resolves them by name; pruning breaks the node with no
  compile error). Release signs with Nyx's own keystore when `keystore.properties` is present,
  else the debug key (`hasReleaseKeystore`).
- **No Google auto-backup:** `allowBackup="false"` plus exclusions in both backup XMLs. The only
  backup is the passphrase-encrypted `.nybk`.
- **Background delivery:** FGS type `specialUse` (not `dataSync`, which Android 15 kills after
  6 h), `|microphone` during calls; battery-optimization exemption; `HeartbeatReceiver` alarm
  every ~2 min as the safety net when the OEM suspends the network with the screen off.

## Verifying on the device (TECNO / HiOS)

- **logcat is muted** for the app by the OEM log limiter — read the in-app **Diagnóstico**
  panel instead, e.g. via `uiautomator dump`.
- **`adb shell screencap` is black inside an open chat** (`FLAG_SECURE`); everywhere else it
  works. In the chat use `uiautomator dump` (the accessibility tree is unaffected) or ⋮ →
  *Capturar pantalla*.
- **HiOS freezes the `:data` instrumented-test process** mid-suite (`do_freezer_trap`);
  `adb shell dumpsys meminfo <pid>` thaws it.
- **A saved bootstrap pref overrides `DEFAULT_BOOTSTRAP`** (only an *absent* pref falls to the
  default; an empty one means LAN-only). After changing the default, a phone that ever saved
  the pref keeps the old list until it is edited in Settings or removed with `run-as`.
- **To learn a node's PeerID without touching it**, dial it with a wrong PeerID: the Noise
  handshake error reports the real key.
- Pulling the database for diagnosis no longer works with a plain `sqlite3`: it is SQLCipher.

## Documentation policy

Keep docs current as the project evolves: when structure, conventions or the toolchain change,
update this file and [docs/architecture.md](docs/architecture.md) in the same change. New dated
entries go in the box at the top (what changed and why); the sections below the box describe
the current state and are edited in place.

- **Plan and checklist:** [docs/PLAN-NYX.md](docs/PLAN-NYX.md) — mark tasks done with the date
  when they close.
- **Play readiness:** [docs/PLAY-STORE.md](docs/PLAY-STORE.md); the policy reasoning behind it
  in [docs/NYX-POLITICA-CONTENIDO.md](docs/NYX-POLITICA-CONTENIDO.md). The privacy policy
  ([docs/politica-privacidad.html](docs/politica-privacidad.html)) and the Play data-safety form
  must say the same thing — change one, change the other.
- **Krypta sync:** every upstream fix triaged goes in [docs/SYNC-KRYPTA.md](docs/SYNC-KRYPTA.md).
- **Monetization:** [docs/MONETIZACION.md](docs/MONETIZACION.md) — launch with none; any paid
  feature must be local to the phone (purchases are tied to a Google account, never to a
  PeerID), and the board card's `tipAddress` is ruled out.
- **Live-test tracking:** what is implemented and unit/probe-tested but not yet confirmed on
  real phones goes in [docs/PRUEBAS-PENDIENTES.md](docs/PRUEBAS-PENDIENTES.md), written as a
  session script with exact steps and expected result; move items to its "Ya verificado en
  Nyx" list, by date, once confirmed. `PRUEBAS-PENDIENTES §N` references dated before
  5 Oct 2026 point to the old numbering, frozen in `docs/PRUEBAS-HISTORICO.md`.
- **Deploy routine:** keep the author's phone on the latest build (`:app:installDebug`) and
  refresh `~/Desktop/nyx-arm64-debug.apk` (`:app:assembleDebug -PslimAbi`, copy
  `app-arm64-v8a-debug.apk`) after any code change, so the author can share it. That APK is
  debug-signed **on purpose**: same signature as the author's build, so it installs over it
  without uninstalling (which would wipe the identity).
- **Kept as Krypta text on purpose** (plan 6.10, 5 Oct 2026): [docs/krypta/](docs/krypta/)
  (inherited design + the archived Krypta narrative of this file),
  [docs/PRUEBAS-HISTORICO.md](docs/PRUEBAS-HISTORICO.md) (frozen test log) and
  [docs/PLAN-senalizacion-descentralizada.md](docs/PLAN-senalizacion-descentralizada.md) (design
  still valid for Nyx; its header note says what to translate). Every other mention of Krypta in
  the docs is deliberate: the sibling project, the sync procedure, inherited debt.
