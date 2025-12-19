package com.example.projekakhir

import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import coil.compose.rememberAsyncImagePainter
import com.example.projekakhir.ui.theme.ProjekAkhirTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.google.firebase.storage.ktx.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID
import com.google.firebase.auth.FirebaseUser
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Delete
import kotlinx.coroutines.flow.Flow
import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [ImageEntity::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun imageDao(): ImageDao
}



// ================= DATA =================

@Entity(tableName = "images")
data class ImageEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val localPath: String,
    val tempatWisataId: String? = null
)
@Dao
interface ImageDao {
    @Insert
    fun insert(image: ImageEntity): Long
    @Query("SELECT * FROM images WHERE id = :imageId")
    fun getImageById(imageId: Long): ImageEntity?
    @Query("SELECT * FROM images WHERE tempatWisataIP
        :firestoreId")
                =
            fun getImageByTempatWisataId(firestoreId: String): ImageEntity?
        @Query("SELECT * FROM images")
        fun getAllImages(): Flow<List<ImageEntity>>
        @Delete
        fun delete(image: ImageEntity)
}
data class TempatWisata(
    val id: String = "",
    val nama: String = "",
    val deskripsi: String = "",
    val gambarUrl: String = ""
)

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object Register : Screen("register")
    object Rekomendasi : Screen("rekomendasi")
}

// ================= ACTIVITY =================



class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Inisialisasi Firebase
        FirebaseApp.initializeApp(this)

        // Ambil user yang sedang login (jika ada)
        val currentUser: FirebaseUser? =
            FirebaseAuth.getInstance().currentUser

        setContent {
            TravelupaTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.White
                ) {
                    AppNavigation(currentUser)
                }
            }
        }
    }
}
// ================= NAVIGATION =================

// ================= LOGIN =================

@Composable
fun LoginScreen(
    onSuccess: () -> Unit,
    onRegister: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Login", style = MaterialTheme.typography.headlineLarge)

        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))

        Button(
            modifier = Modifier.fillMaxWidth(),
            enabled = !loading,
            onClick = {
                loading = true
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            FirebaseAuth.getInstance()
                                .signInWithEmailAndPassword(email, password)
                                .await()
                        }
                        onSuccess()
                    } catch (e: Exception) {
                        error = e.localizedMessage
                    }
                    loading = false
                }
            }
        ) {
            if (loading) CircularProgressIndicator(modifier = Modifier.size(20.dp))
            else Text("Login")
        }

        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
        }

        TextButton(onClick = onRegister) {
            Text("Belum punya akun? Daftar")
        }
    }
}

// ================= REGISTER =================

@Composable
fun RegisterScreen(
    onSuccess: () -> Unit,
    onBack: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("Register", style = MaterialTheme.typography.headlineLarge)

        Spacer(Modifier.height(16.dp))

        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") })
        OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password") }, visualTransformation = PasswordVisualTransformation())
        OutlinedTextField(value = confirm, onValueChange = { confirm = it }, label = { Text("Konfirmasi") }, visualTransformation = PasswordVisualTransformation())

        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                if (password != confirm) {
                    error = "Password tidak cocok"
                    return@Button
                }

                scope.launch {
                    try {
                        FirebaseAuth.getInstance()
                            .createUserWithEmailAndPassword(email, password)
                            .await()
                        onSuccess()
                    } catch (e: Exception) {
                        error = e.localizedMessage
                    }
                }
            }
        ) {
            Text("Daftar")
        }

        TextButton(onClick = onBack) { Text("Kembali") }
    }
}


@Composable
fun AppNavigation(currentUser: FirebaseUser?) {

    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = if (currentUser != null)
            Screen.RekomendasiTempat.route
        else
            Screen.Greeting.route
    ) {

        composable(Screen.Greeting.route) {
            GreetingScreen(
                onStart = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Greeting.route) {
                            inclusive = true
                        }
                    }
                }
            )
        }

        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Screen.RekomendasiTempat.route) {
                        popUpTo(Screen.Login.route) {
                            inclusive = true
                        }
                    }
                }
            )
        }

        composable(Screen.RekomendasiTempat.route) {
            RekomendasiTempatScreen(
                onBackToLogin = {
                    FirebaseAuth.getInstance().signOut()
                    navController.navigate(Screen.Greeting.route) {
                        popUpTo(Screen.RekomendasiTempat.route) {
                            inclusive = true
                        }
                    }
                }
            )
        }
    }
}

// ================= REKOMENDASI =================

@Composable
fun RekomendasiTempatScreen(onLogout: () -> Unit) {
    val firestore = Firebase.firestore
    var list by remember { mutableStateOf<List<TempatWisata>>(emptyList()) }
    var showDialog by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = firestore.collection("tempat_wisata")
            .addSnapshotListener { snap, _ ->
                list = snap?.documents?.map {
                    it.toObject(TempatWisata::class.java)!!.copy(id = it.id)
                } ?: emptyList()
            }
        onDispose { listener.remove() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Rekomendasi Tempat") },
                actions = {
                    IconButton(onClick = {
                        FirebaseAuth.getInstance().signOut()
                        onLogout()
                    }) {
                        Icon(Icons.Default.MoreVert, "Logout")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showDialog = true }) {
                Icon(Icons.Default.Add, "Tambah")
            }
        }
    ) { padding ->
        LazyColumn(Modifier.padding(padding).padding(16.dp)) {
            items(list, key = { it.id }) {
                TempatItem(it) {
                    firestore.collection("tempat_wisata").document(it.id).delete()
                }
            }
        }
    }

    if (showDialog) TambahTempatWisataDialog { showDialog = false }
}

@Composable
fun TempatItem(item: TempatWisata, onDelete: () -> Unit) {
    Card {
        Column {
            Image(
                painter = rememberAsyncImagePainter(item.gambarUrl),
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().height(180.dp),
                contentScale = ContentScale.Crop
            )
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(item.nama, style = MaterialTheme.typography.titleMedium)
                    Text(item.deskripsi)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, "Delete")
                }
            }
        }
    }
}

// ================= TAMBAH DATA =================

@Composable
fun TambahTempatWisataDialog(onDismiss: () -> Unit) {
    var nama by remember { mutableStateOf("") }
    var deskripsi by remember { mutableStateOf("") }
    var uri by remember { mutableStateOf<Uri?>(null) }
    val scope = rememberCoroutineScope()

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri = it }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Tempat Wisata") },
        text = {
            Column {
                TextField(nama, { nama = it }, label = { Text("Nama") })
                TextField(deskripsi, { deskripsi = it }, label = { Text("Deskripsi") })
                Button(onClick = { launcher.launch("image/*") }) {
                    Text("Pilih Gambar")
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                scope.launch {
                    uri?.let { uploadData(nama, deskripsi, it) }
                    onDismiss()
                }
            }) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

suspend fun uploadData(nama: String, deskripsi: String, uri: Uri) {
    try {
        val ref = Firebase.storage.reference.child("images/${UUID.randomUUID()}")
        ref.putFile(uri).await()
        val url = ref.downloadUrl.await()

        Firebase.firestore.collection("tempat_wisata")
            .add(TempatWisata(nama = nama, deskripsi = deskripsi, gambarUrl = url.toString()))
            .await()
    } catch (e: Exception) {
        Log.e("UPLOAD", "Gagal upload", e)
    }
}
@Composable
fun GreetingScreen(
    onStart: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Text(
                text = "Selamat Datang di Travelupa!",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Solusi buat kamu yang lupa kemana-mana",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center
            )
        }

        Button(
            onClick = onStart,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
                .fillMaxWidth()
        ) {
            Text(text = "Mulai")
        }
    }
}
fun saveImageLocally(context: Context, uri: Uri): String {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri)

        val file = File(
            context.filesDir,
            "image_${System.currentTimeMillis()}.jpg"
        )

        inputStream?.use { input ->
            file.outputStream().use { output ->
                input.copyTo(output)
            }
        }

        Log.d("ImageSave", "Image saved successfully to: ${file.absolutePath}")
        file.absolutePath

    } catch (e: Exception) {
        Log.e("ImageSave", "Error saving image", e)
        throw e
    }
}

fun uploadImageToFirestore(
    firestore: FirebaseFirestore,
    context: Context,
    imageUri: Uri,
    tempatWisata: TempatWisata,
    onSuccess: (TempatWisata) -> Unit,
    onFailure: (Exception) -> Unit
) {
    val db = Room.databaseBuilder(
        context.applicationContext,
        AppDatabase::class.java,
        "travelupa-database"
    ).build()

    val imageDao = db.imageDao()

    CoroutineScope(Dispatchers.IO).launch {
        try {
            // Simpan gambar ke penyimpanan lokal
            val localPath = saveImageLocally(context, imageUri)

            // Simpan path ke Room
            imageDao.insert(
                ImageEntity(localPath = localPath)
            )

            // Update data tempat wisata
            val updatedTempatWisata = tempatWisata.copy(
                gambarUriString = localPath
            )

            // Simpan ke Firestore
            firestore.collection("tempat_wisata")
                .add(updatedTempatWisata)
                .addOnSuccessListener {
                    onSuccess(updatedTempatWisata)
                }
                .addOnFailureListener { e ->
                    onFailure(e)
                }

        } catch (e: Exception) {
            onFailure(e)
        }
    }
}
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GalleryScreen(
    imageDao: ImageDao,
    onImageSelected: (Uri) -> Unit,
    onBack: () -> Unit
) {
    val images by imageDao.getAllImages()
        .collectAsState(initial = emptyList())

    var showAddImageDialog by remember { mutableStateOf(false) }
    var selectedImageEntity by remember { mutableStateOf<ImageEntity?>(null) }
    var showDeleteConfirmation by remember { mutableStateOf<ImageEntity?>(null) }

    val context = LocalContext.current

    LaunchedEffect(images) {
        Log.d("GalleryScreen", "Total images: ${images.size}")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Gallery") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddImageDialog = true }
            ) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = "Add Image"
                )
            }
        }
    ) { paddingValues ->

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.padding(paddingValues)
        ) {
            items(images) { image ->
                Image(
                    painter = rememberAsyncImagePainter(image.localPath),
                    contentDescription = null,
                    modifier = Modifier
                        .size(100.dp)
                        .padding(4.dp)
                        .clickable {
                            selectedImageEntity = image
                            onImageSelected(Uri.parse(image.localPath))
                        },
                    contentScale = ContentScale.Crop
                )
            }
        }
    }

    if (showAddImageDialog) {
        AddImageDialog(
            onDismiss = { showAddImageDialog = false },
            onImageAdded = { uri ->
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val localPath = saveImageLocally(context, uri)
                        imageDao.insert(ImageEntity(localPath = localPath))
                    } catch (e: Exception) {
                        Log.e("ImageSave", "Failed to save image", e)
                    }
                }
                showAddImageDialog = false
            }
        )
    }

    selectedImageEntity?.let { image ->
        ImageDetailDialog(
            imageEntity = image,
            onDismiss = { selectedImageEntity = null },
            onDelete = { showDeleteConfirmation = it }
        )
    }

    showDeleteConfirmation?.let { imageToDelete ->
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = null },
            title = { Text("Delete Image") },
            text = { Text("Are you sure you want to delete this image?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        CoroutineScope(Dispatchers.IO).launch {
                            imageDao.delete(imageToDelete)
                            val file = File(imageToDelete.localPath)
                            if (file.exists()) file.delete()
                        }
                        showDeleteConfirmation = null
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun AddImageDialog(
    onDismiss: () -> Unit,
    onImageAdded: (Uri) -> Unit
) {
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    val context = LocalContext.current

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        imageUri = uri
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        bitmap?.let {
            imageUri = saveBitmapToUri(context, it)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add New Image") },
        text = {
            Column {
                imageUri?.let { uri ->
                    Image(
                        painter = rememberAsyncImagePainter(uri),
                        contentDescription = "Selected Image",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentScale = ContentScale.Crop
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row {
                    Button(
                        onClick = { imagePickerLauncher.launch("image/*") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Select from File")
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = { cameraLauncher.launch(null) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Take Photo")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    imageUri?.let { onImageAdded(it) }
                }
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun ImageDetailDialog(
    imageEntity: ImageEntity,
    onDismiss: () -> Unit,
    onDelete: (ImageEntity) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        text = {
            Image(
                painter = rememberAsyncImagePainter(imageEntity.localPath),
                contentDescription = "Detailed Image",
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
                contentScale = ContentScale.Crop
            )
        },
        confirmButton = {
            Row {
                Button(onClick = { onDelete(imageEntity) }) {
                    Text("Delete")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = onDismiss) {
                    Text("Close")
                }
            }
        }
    )
}
fun saveBitmapToUri(context: Context, bitmap: Bitmap): Uri {
    val file = File(context.cacheDir, "${UUID.randomUUID()}.jpg")
    val outputStream = FileOutputStream(file)
    bitmap.compress(Bitmap.CompressFormat.JPEG, 100, outputStream)
    outputStream.close()
    return Uri.fromFile(file)
}




// ================= PREVIEW =================

@Preview(showBackground = true)
@Composable
fun PreviewApp() {
    ProjekAkhirTheme {
        Text("Preview")
    }
}
