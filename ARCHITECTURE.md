# Smart Motion - Architecture Documentation

## Architecture Pattern: MVVM (Model-View-ViewModel)

### Overview

Smart Motion follows clean MVVM architecture with clear separation of concerns:

```
┌──────────────────────────────────────────────────────────────┐
│                         Presentation Layer                    │
│  ┌────────────────────────────────────────────────────────┐  │
│  │             Jetpack Compose UI (Screens)               │  │
│  │   • SplashScreen, RoleSelectionScreen, etc.           │  │
│  └────────────────────────────────────────────────────────┘  │
│                            ↕                                  │
│  ┌────────────────────────────────────────────────────────┐  │
│  │                   ViewModels                            │  │
│  │   • VehicleViewModel, AuthViewModel                    │  │
│  │   • Manages UI state with StateFlow                    │  │
│  └────────────────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────────────┘
                            ↕
┌──────────────────────────────────────────────────────────────┐
│                        Domain Layer                           │
│  ┌────────────────────────────────────────────────────────┐  │
│  │                    Repositories                         │  │
│  │   • VehicleRepository, AuthRepository                  │  │
│  │   • Business logic and data operations                 │  │
│  └────────────────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────────────┘
                            ↕
┌──────────────────────────────────────────────────────────────┐
│                         Data Layer                            │
│  ┌────────────────────────────────────────────────────────┐  │
│  │                 Firebase Services                       │  │
│  │   • Firestore (Database)                               │  │
│  │   • Firebase Auth (Authentication)                     │  │
│  └────────────────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────────────┘
```

## Layer Breakdown

### 1. Presentation Layer

**UI Components (Jetpack Compose)**

Location: `app/src/main/java/com/cc/SmartTraffic/ui/screens/`

Responsibilities:

- Render UI based on ViewModel state
- Handle user interactions
- Pass events to ViewModel
- Stateless composables

Example Flow:

```kotlin
@Composable
fun RegistrationScreen(viewModel: VehicleViewModel, ...) {
    val vehicleNumber by viewModel.vehicleNumber.collectAsState()
    
    OutlinedTextField(
        value = vehicleNumber,
        onValueChange = viewModel::updateVehicleNumber
    )
}
```

**ViewModels**

Location: `app/src/main/java/com/cc/SmartTraffic/ui/viewmodel/`

Responsibilities:

- Expose UI state via StateFlow
- Handle business logic
- Call repository methods
- Survive configuration changes

Example:

```kotlin
@HiltViewModel
class VehicleViewModel @Inject constructor(
    private val repository: VehicleRepository
) : ViewModel() {
    private val _vehicleNumber = MutableStateFlow("")
    val vehicleNumber: StateFlow<String> = _vehicleNumber.asStateFlow()
    
    fun updateVehicleNumber(value: String) {
        _vehicleNumber.value = value
    }
}
```

### 2. Domain Layer

**Repositories**

Location: `app/src/main/java/com/cc/SmartTraffic/data/repository/`

Responsibilities:

- Abstract data sources
- Perform CRUD operations
- Convert data to domain models
- Handle errors gracefully

Example:

```kotlin
@Singleton
class VehicleRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    suspend fun saveVehicle(vehicle: EmergencyVehicle): Result<String> {
        return try {
            val docRef = firestore.collection("emergency_vehicles").document()
            docRef.set(vehicle.toMap()).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
```

### 3. Data Layer

**Models**

Location: `app/src/main/java/com/cc/SmartTraffic/data/model/`

Data classes representing app entities:

```kotlin
data class EmergencyVehicle(
    val id: String = "",
    val vehicleNumber: String = "",
    val vehicleType: VehicleType = VehicleType.AMBULANCE,
    val driverName: String = "",
    val contactNumber: String = "",
    val destination: GeoPoint? = null,
    val timestamp: Long = System.currentTimeMillis()
)
```

**Firebase Services**

- **Firestore**: NoSQL database for vehicle data
- **Firebase Auth**: Email/password authentication for officials

## Dependency Injection (Hilt)

### Module Structure

```kotlin
@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    
    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth {
        return FirebaseAuth.getInstance()
    }
    
    @Provides
    @Singleton
    fun provideFirebaseFirestore(): FirebaseFirestore {
        return FirebaseFirestore.getInstance()
    }
}
```

### Injection Flow

1. **Application Class** (`SmartMotionApp.kt`)
    - Annotated with `@HiltAndroidApp`
    - Initializes Hilt dependency graph

2. **Activity** (`MainActivity.kt`)
    - Annotated with `@AndroidEntryPoint`
    - Enables dependency injection

3. **ViewModels**
    - Annotated with `@HiltViewModel`
    - Constructor injection with `@Inject`
    - Automatically provided by Hilt

4. **Repositories**
    - Annotated with `@Singleton`
    - Constructor injection with `@Inject`
    - Injected into ViewModels

## Navigation Architecture

### NavGraph Setup

```kotlin
@Composable
fun NavGraph(navController: NavHostController) {
    val authViewModel: AuthViewModel = hiltViewModel()
    val vehicleViewModel: VehicleViewModel = hiltViewModel()
    
    NavHost(navController, startDestination = Screen.Splash.route) {
        composable(Screen.Splash.route) {
            SplashScreen(onNavigate = { 
                navController.navigate(Screen.RoleSelection.route)
            })
        }
        // ... other screens
    }
}
```

### Screen Routes

```kotlin
sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object RoleSelection : Screen("role_selection")
    object Registration : Screen("registration")
    object Map : Screen("map")
    object Login : Screen("login")
    object Dashboard : Screen("dashboard")
}
```

## State Management

### UI State Pattern

```kotlin
sealed class UiState<out T> {
    object Idle : UiState<Nothing>()
    object Loading : UiState<Nothing>()
    data class Success<T>(val data: T) : UiState<T>()
    data class Error(val message: String) : UiState<Nothing>()
}
```

### Usage in ViewModel

```kotlin
private val _saveVehicleState = MutableStateFlow<UiState<String>>(UiState.Idle)
val saveVehicleState: StateFlow<UiState<String>> = _saveVehicleState.asStateFlow()

fun saveVehicle() {
    viewModelScope.launch {
        _saveVehicleState.value = UiState.Loading
        val result = repository.saveVehicle(vehicle)
        _saveVehicleState.value = if (result.isSuccess) {
            UiState.Success(result.getOrNull()!!)
        } else {
            UiState.Error(result.exceptionOrNull()?.message ?: "Error")
        }
    }
}
```

### Usage in UI

```kotlin
val state by viewModel.saveVehicleState.collectAsState()

when (state) {
    is UiState.Loading -> CircularProgressIndicator()
    is UiState.Success -> Text("Saved!")
    is UiState.Error -> Text((state as UiState.Error).message)
    is UiState.Idle -> {}
}
```

## Real-time Data Flow

### Firestore Real-time Listener

```kotlin
fun getActiveVehicles(): Flow<List<EmergencyVehicle>> = callbackFlow {
    val listener = firestore.collection("emergency_vehicles")
        .whereEqualTo("status", "ACTIVE")
        .addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            
            val vehicles = snapshot?.documents?.mapNotNull { 
                it.toObject(EmergencyVehicle::class.java)
            } ?: emptyList()
            
            trySend(vehicles)
        }
    
    awaitClose { listener.remove() }
}
```

### Consumption in ViewModel

```kotlin
fun loadActiveVehicles() {
    viewModelScope.launch {
        repository.getActiveVehicles()
            .catch { e -> _state.value = UiState.Error(e.message ?: "Error") }
            .collect { vehicles -> _state.value = UiState.Success(vehicles) }
    }
}
```

## Threading Model

### Coroutines & Dispatchers

- **Main**: UI updates (Compose recomposition)
- **IO**: Network/Database operations (Firestore calls)
- **Default**: Computation-heavy tasks

Example:

```kotlin
suspend fun saveVehicle(vehicle: EmergencyVehicle): Result<String> = 
    withContext(Dispatchers.IO) {
        try {
            // Firestore operation on IO thread
            firestore.collection("vehicles").add(vehicle).await()
            Result.success("saved")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
```

## Material 3 Theme Architecture

### Color Scheme

```kotlin
private val LightColorScheme = lightColorScheme(
    primary = PrimaryBlue,
    onPrimary = TextOnDark,
    primaryContainer = PrimaryBlueLight,
    // ... other colors
)

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryBlueLight,
    // ... adapted for dark mode
)
```

### Dynamic Colors (Material You)

```kotlin
@Composable
fun STTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context)
            else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    
    MaterialTheme(colorScheme = colorScheme, content = content)
}
```

## Testing Strategy

### Unit Tests

**ViewModel Tests:**

```kotlin
@Test
fun `saveVehicle with valid data returns success`() = runTest {
    // Given
    val vehicle = EmergencyVehicle(...)
    coEvery { repository.saveVehicle(vehicle) } returns Result.success("id")
    
    // When
    viewModel.saveVehicle()
    
    // Then
    assert(viewModel.saveVehicleState.value is UiState.Success)
}
```

**Repository Tests:**

```kotlin
@Test
fun `getActiveVehicles returns vehicles from Firestore`() = runTest {
    // Mock Firestore, test repository logic
}
```

### Integration Tests

**Navigation Tests:**

```kotlin
@Test
fun `clicking emergency driver navigates to registration`() {
    composeTestRule.setContent {
        NavGraph(navController)
    }
    
    composeTestRule.onNodeWithText("Emergency Driver").performClick()
    assert(navController.currentDestination?.route == "registration")
}
```

## Performance Considerations

### Compose Optimizations

1. **Remember values**: Use `remember` for expensive calculations
2. **Stable parameters**: Pass immutable data to composables
3. **Key for LazyColumn**: Use unique IDs for list items
4. **Avoid unnecessary recomposition**: Use `derivedStateOf` when needed

### Firebase Optimizations

1. **Indexed queries**: Index Firestore fields used in queries
2. **Limit results**: Use `.limit()` for large collections
3. **Offline persistence**: Enable for better UX
4. **Batch operations**: Use batch writes when saving multiple documents

### Memory Management

1. **Lifecycle awareness**: ViewModels survive config changes
2. **Dispose resources**: Clean up MapView in `DisposableEffect`
3. **Flow cancellation**: Flows auto-cancel when ViewModel clears
4. **Image loading**: Use Coil for efficient image caching (if needed)

## Security Best Practices

### Firestore Security Rules

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    // Only authenticated users can read
    match /emergency_vehicles/{document=**} {
      allow read: if request.auth != null;
      allow create: if true; // Emergency drivers don't need auth
      allow update, delete: if request.auth != null;
    }
  }
}
```

### API Keys

- `google-services.json`: Contains Firebase config
- MapLibre: No API key required (OSM tiles)
- Keep sensitive keys out of version control

### Data Validation

```kotlin
private fun validateForm(): String? {
    return when {
        vehicleNumber.isBlank() -> "Vehicle number required"
        contactNumber.length < 10 -> "Invalid contact number"
        destination == null -> "Select destination"
        else -> null
    }
}
```

---

**This architecture ensures:**

- ✅ Separation of concerns
- ✅ Testability
- ✅ Maintainability
- ✅ Scalability
- ✅ Clean code structure
