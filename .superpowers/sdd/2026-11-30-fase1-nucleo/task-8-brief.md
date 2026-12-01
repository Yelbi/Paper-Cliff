### Task 8: Datos: Room, DataStore y repositorios

**Files:**
- Create: `app/src/main/kotlin/com/papercliff/app/data/{PaperCliffDb.kt, Entities.kt, Daos.kt, Converters.kt, CarouselRepository.kt, EditRepository.kt, SettingsRepository.kt}`, `app/src/main/kotlin/com/papercliff/app/media/MediaRepository.kt` (solo la interfaz y sus tipos; la implementación es de la Tarea 9)
- Create: `app/src/test/kotlin/com/papercliff/app/testing/FakeMediaRepository.kt`
- Modify: `AppGraph.kt` (añade `db`, `carousels`, `edits` y `settings`)
- Test: `app/src/test/kotlin/com/papercliff/app/data/{CarouselRepositoryTest.kt, SettingsRepositoryTest.kt}`

**Interfaces:**
- Consumes: el modelo (Tarea 4), `Rotation` (Tarea 5) y `ThemeMode` (Tarea 2).
- Produces (galería, en `media/MediaRepository.kt`):
  - `data class Album(val ref: AlbumRef, val name: String, val count: Int, val cover: MediaKey?)`
  - `enum class MediaAccess { FULL, PARTIAL, NONE }`
  - `interface MediaRepository { suspend fun access(): MediaAccess; suspend fun albums(): List<Album>; suspend fun items(ref: AlbumRef): List<MediaKey>; suspend fun exists(m: MediaKey): Boolean }`
- Produces (datos):
  - `interface UsageDao { suspend fun add(hourStart: Long, cpuMs: Long, changes: Int); fun since(fromHour: Long): Flow<List<UsageHourEntity>> }`, donde `add` suma a la fila de esa hora o la crea.
  - **Esquema v1:**
    - `carousel(id PK auto, name, target, interval_min, order_mode, transition, trig_unlock, trig_double_tap, trig_charge, wait_screen_off, blur_on_home, album_kind NULL, album_bucket_id NULL, album_name NULL, created_at)`
    - `carousel_item(id PK auto, carousel_id FK→carousel ON DELETE CASCADE, position, media_key)`
    - `media_edit(media_key PK, filter, blur_px, dim_pct, zoom_pct, pan_x, pan_y)`
    - `screen_assignment(screen PK, carousel_id NULL, fixed_media_key NULL)`
    - `rotation_state(carousel_id PK, cycle, idx, last_change_at, temp_media_key NULL, bag TEXT /* claves separadas por \n */)`
    - `usage_hour(hour_start PK, cpu_ms, changes)`
    - El esquema se exporta a `app/schemas/`.
  - `class CarouselRepository(db: PaperCliffDb, media: MediaRepository, clock: Clock)` con:
    - `fun observeCarousels(): Flow<List<Carousel>>`, `fun observeAssignments(): Flow<Map<Screen, ScreenAssignment>>`, `fun observeRotations(): Flow<Map<Long, RotationState>>`
    - `suspend fun get(id: Long): Carousel?`, `suspend fun save(c: Carousel): Long`, `suspend fun delete(id: Long)`
    - `suspend fun assign(carouselId: Long, target: Target)`, `suspend fun assignScreen(screen: Screen, carouselId: Long)`, `suspend fun assignFixed(screen: Screen, media: MediaKey)`
    - `suspend fun resolvedItems(c: Carousel): List<MediaKey>` y `suspend fun current(screen: Screen): MediaKey?`
    - `suspend fun advance(carouselId: Long): MediaKey?`, `suspend fun resetClock(carouselIds: Set<Long>)`
    - `suspend fun applyMedia(media: MediaKey, screens: Set<Screen>, keep: Boolean)`, `suspend fun dropMissing(carouselId: Long, media: MediaKey)`
  - `class EditRepository(db)`: `suspend fun get(m: MediaKey): Edit`, `suspend fun put(m: MediaKey, e: Edit)`, `fun observe(m: MediaKey): Flow<Edit>`
  - `enum class LockScreenMode(val label: String) { AUTO("Automática"), ANIMATED("Animada"), STATIC("Foto fija") }`. No se guarda ninguna «presencia» detectada: `LockPlacement` (Tarea 11) la calcula al momento.
  - `data class Settings(val themeMode: ThemeMode = SYSTEM, val masterDoubleTap: Boolean = true, val masterScreenOffOnly: Boolean = true, val lowBatteryPause: Boolean = true, val lowBatteryThreshold: Int = 20, val lockScreenMode: LockScreenMode = AUTO, val paused: Boolean = false, val pausedRemainingSec: Int = -1, val onboardingDone: Boolean = false)`
  - `class SettingsRepository(dataStore: DataStore<Preferences>)`: `val settings: Flow<Settings>`, `suspend fun update(f: (Settings) -> Settings)`
- **Qué hace `assign` con cada destino:**

  | Destino | Bloqueo | Inicio |
  |---|---|---|
  | BOTH | C | C |
  | LOCK_ONLY | C | `Fixed(lo que se veía en el inicio)`, o `None` |
  | HOME_ONLY | `Fixed(lo que se veía en el bloqueo)`, o `None` | C |
  | DISTINCT | C | sin cambios; si era C, `Fixed(su actual)` |

  Al borrar un carrusel, las pantallas que lo usaban quedan en `None`. Si una pantalla no tiene carrusel (`Fixed` o `None`), `applyMedia` la deja en `Fixed(media)`.

- [ ] **Paso 1: escribir las pruebas que fallan** (Robolectric, con la base de datos en memoria).

```kotlin
@RunWith(AndroidJUnit4::class)
class CarouselRepositoryTest {
    // setUp: Room.inMemoryDatabaseBuilder + FakeMediaRepository + reloj fijo en 1_000
    @Test fun save_thenObserve_keepsItemOrder() = runTest { val id = repo.save(Carousel(name = "Viajes", items = keys(3))); assertEquals(keys(3), repo.observeCarousels().first().single { it.id == id }.items) }
    @Test fun assign_both_setsBoth() = runTest { /* … */ assertEquals(mapOf(LOCK to CarouselRef(id), HOME to CarouselRef(id)), repo.observeAssignments().first()) }
    @Test fun assign_lockOnly_freezesHomeOnItsCurrentImage() = runTest { /* inicio con B mostrando b2; assign(A, LOCK_ONLY) */ assertEquals(Fixed(MediaKey("b2")), repo.observeAssignments().first()[HOME]) }
    @Test fun assign_distinct_keepsOtherHome() = runTest { /* inicio con B; assign(A, DISTINCT) */ assertEquals(CarouselRef(b), repo.observeAssignments().first()[HOME]) }
    @Test fun applyMedia_keep_insertsAfterCurrent_inBothScreens() = runTest { /* bloqueo A y inicio B; applyMedia(x, {LOCK, HOME}, keep = true) */ assertEquals(x, repo.current(LOCK)); assertEquals(x, repo.current(HOME)); assertTrue(x in repo.get(a)!!.items) }
    @Test fun applyMedia_noCarousel_assignsFixed() = runTest { repo.applyMedia(x, setOf(LOCK), keep = true); assertEquals(Fixed(x), repo.observeAssignments().first()[LOCK]) }
    @Test fun dropMissing_removesItem_keepsCurrentValid() = runTest { /* actual = m2; dropMissing(m2) */ assertFalse(MediaKey("m2") in repo.get(id)!!.items); assertNotNull(repo.current(LOCK)) }
    @Test fun delete_clearsAssignments() = runTest { /* … */ assertEquals(ScreenAssignment.None, repo.observeAssignments().first()[LOCK]) }
    @Test fun rotation_survivesReopen() = runTest { /* advance(); cerrar la BD; abrir otra sobre el mismo archivo */ assertEquals(before, reopened.current(LOCK)) }
}
@RunWith(AndroidJUnit4::class)
class SettingsRepositoryTest { @Test fun defaults_matchSpec() = runTest { assertEquals(Settings(), repo.settings.first()) } }
```

- [ ] **Paso 2: ejecutarlas y ver que fallan.**
  - Run: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.data.*"`
  - Expected: no compila.
- [ ] **Paso 3: implementar las entidades, los DAO y los repositorios** con las firmas de arriba.
  - `advance` usa `Rotation.next` con los `resolvedItems` actuales y guarda el estado en una transacción.
  - `current(screen)` resuelve la asignación: carrusel → `Rotation.current`, `Fixed` → su `media` y `None` → `null`.
- [ ] **Paso 4: ejecutar y ver que pasan.**
  - Run: el comando del paso 2.
  - Expected: 10 pruebas superadas y `app/schemas/…/1.json` generado.
- [ ] **Paso 5: commit.** `git commit -m "Datos: Room, DataStore y repositorios"` (incluido `app/schemas`)

