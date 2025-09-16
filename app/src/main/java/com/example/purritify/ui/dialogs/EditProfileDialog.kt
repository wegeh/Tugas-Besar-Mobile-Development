package com.example.purritify.ui.dialogs

import android.app.Activity
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import java.util.Locale
import android.graphics.Bitmap
import android.Manifest
import android.annotation.SuppressLint
import android.location.Location
import android.location.LocationManager
import com.google.android.gms.location.LocationServices
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.focus.onFocusChanged
import androidx.core.content.ContextCompat
import coil.compose.rememberAsyncImagePainter
import java.io.*
import com.example.purritify.util.getCountryName
import com.example.purritify.util.getCountryCode
import com.example.purritify.util.countryNames

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileDialog(
    initialPhotoUrl: String?,
    initialLocation: String,
    oldPhotoFile: File?,
    onDismiss: () -> Unit,
    onSave: (String?, File?) -> Unit,
) {
    val context = LocalContext.current
    var location by remember { mutableStateOf(getCountryName(initialLocation)) }
    var locationError by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var photoFile by remember { mutableStateOf<File?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            photoUri = it
            photoFile = copyUriToFile(context, it, "profile_photo_gallery.jpg")
        }
    }
  
    var cameraImageUri by remember { mutableStateOf<Uri?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success && cameraImageUri != null) {
            photoUri = cameraImageUri
            photoFile = uriToFile(context, cameraImageUri!!)
        }
    }

    fun openCamera() {
        val photoFile = createImageFile(context)
        cameraImageUri = getUriForFile(context, photoFile)
        cameraLauncher.launch(cameraImageUri)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF121212)),
            color = Color(0xFF121212),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp) .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Edit Profile",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 24.dp)
                )
               
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .clip(CircleShape)
                            .border(2.dp, Color(0xFF1DB954), CircleShape)
                            .background(Color.DarkGray)
                            .clickable { galleryLauncher.launch("image/*") },
                        contentAlignment = Alignment.Center
                    ) {
                        val painter = rememberAsyncImagePainter(photoUri ?: initialPhotoUrl)
                        Image(
                            painter = painter,
                            contentDescription = "Profile Photo",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { galleryLauncher.launch("image/*") },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = "Pick from Gallery", tint = Color.White)
                    }
                    CameraPermissionButton(onGranted = { openCamera() })
                    LocationPermissionButton(
                        onLocationResult = { countryCode ->
                            if (countryCode != null) {
                                location = getCountryName(countryCode)
                                locationError = ""
                            } else {
                                locationError = "Gagal mendeteksi lokasi"
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                SearchbarWithSuggestion(
                    value = location,
                    onValueChange = {
                        location = it
                        locationError = ""
                    },
                    countryNames = countryNames,
                    isError = locationError.isNotEmpty(),
                    label = "Country Name"
                )
                if (locationError.isNotEmpty()) {
                    Text(
                        text = locationError,
                        color = Color.Red,
                        fontSize = 13.sp,
                        modifier = Modifier.align(Alignment.Start)
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF333333)),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Cancel", fontWeight = FontWeight.Medium, fontSize = 16.sp, color = Color.White)
                    }
                    Button(
                        onClick = {
                            if (location.isBlank()) {
                                locationError = "Location cannot be empty!"
                                return@Button
                            }
                            val normalizedLocation = location.trim().lowercase()
                            val isValidCountry = countryNames.any { it.lowercase() == normalizedLocation }
                            if (!isValidCountry) {
                                locationError = "Country is not valid"
                                isLoading = false
                                return@Button
                            }

                            isLoading = true
                            val isLocationChanged = location != initialLocation
                            val isPhotoChanged = photoFile != null

                            if (!isLocationChanged && !isPhotoChanged) {
                                isLoading = false
                                onDismiss()
                                return@Button
                            }
                            val photoToSend = photoFile ?: oldPhotoFile
                            val isoCodeToSend = getCountryCode(location.trim())
                            if (isoCodeToSend.isNullOrBlank()) {
                                locationError = "Country is not valid"
                                isLoading = false
                                return@Button
                            }
                            onSave(isoCodeToSend, photoToSend)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1DB954)),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        enabled = !isLoading
                    ) {
                        Text("Save", fontWeight = FontWeight.Medium, fontSize = 16.sp, color = Color.White)
                    }
                }
            }
        }
    }
}

fun copyUriToFile(context: Context, uri: Uri, filename: String): File? {
    val destFile = File(context.cacheDir, filename)
    try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output)
            }
        }
    } catch (e: Exception) {
        e.printStackTrace()
        return null
    }
    return destFile
}

fun uriToFile(context: Context, uri: Uri): File? {
    return copyUriToFile(context, uri, "profile_photo_camera.jpg")
}

fun createImageFile(context: Context): File {
    val dir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
    return File.createTempFile("profile_photo_", ".jpg", dir)
}


fun getUriForFile(context: Context, file: File): Uri {
    val authority = context.packageName + ".provider"
    return androidx.core.content.FileProvider.getUriForFile(context, authority, file)
}

@Composable
fun CameraPermissionButton(onGranted: () -> Unit) {
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            onGranted()
        } else {
            Toast.makeText(context, "Izinkan akses kamera untuk mengambil foto", Toast.LENGTH_SHORT).show()
        }
    }

    IconButton(
        onClick = {
            if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED
            ) {
                onGranted()
            } else {
                permissionLauncher.launch(android.Manifest.permission.CAMERA)
            }
        },
        modifier = Modifier.size(40.dp)
    ) {
        Icon(Icons.Filled.CameraAlt, contentDescription = "Take Photo", tint = Color.White)
    }
}

fun getCountryCodeFromLatLng(context: Context, lat: Double, lng: Double): String? {
    return try {
        val geocoder = Geocoder(context, Locale.getDefault())
        val addresses = geocoder.getFromLocation(lat, lng, 1)
        if (!addresses.isNullOrEmpty()) {
            addresses[0].countryCode 
        } else {
            null
        }
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

@Composable
fun LocationPermissionButton(onLocationResult: (String?) -> Unit) {
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            detectCurrentCountry(context, onLocationResult)
        } else {
            Toast.makeText(context, "Izinkan akses lokasi!", Toast.LENGTH_SHORT).show()
        }
    }
    IconButton(onClick = {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED
        ) {
            detectCurrentCountry(context, onLocationResult)
        } else {
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }, modifier = Modifier.size(40.dp)) {
        Icon(Icons.Filled.LocationOn, contentDescription = "Auto Detect Location", tint = Color.White)
    }
}

@SuppressLint("MissingPermission")
fun detectCurrentCountry(context: Context, onResult: (String?) -> Unit) {
    val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
    fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
        if (location != null) {
            android.util.Log.d("LocationDebug", "Got location: lat=${location.latitude}, lng=${location.longitude}")
            val code = getCountryCodeFromLatLng(context, location.latitude, location.longitude)
            android.util.Log.d("LocationDebug", "Country code resolved: $code")
            onResult(code)
        } else {
            android.util.Log.d("LocationDebug", "Location is null")
            onResult(null)
        }
    }.addOnFailureListener {
        android.util.Log.d("LocationDebug", "Failed to get location")
        onResult(null)
    }
}

@Composable
fun SearchbarWithSuggestion(
    value: String,
    onValueChange: (String) -> Unit,
    countryNames: List<String>,
    isError: Boolean = false,
    label: String = "Country Name",
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf(value) }
    var showSuggestion by remember { mutableStateOf(false) }

    LaunchedEffect(value) { searchQuery = value }

    val matchingCountries = remember(searchQuery) {
        if (searchQuery.isBlank()) countryNames
        else countryNames.filter { it.contains(searchQuery, ignoreCase = true) }
    }

    Column(modifier) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = {
                searchQuery = it
                onValueChange(it)
                showSuggestion = true
            },
            label = { Text(label, color = Color.LightGray) },
            isError = isError,
            singleLine = true,
            colors = TextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                cursorColor = Color.White,
                focusedIndicatorColor = Color(0xFF1DB954),
                unfocusedIndicatorColor = Color.Gray,
                focusedLabelColor = Color.LightGray,
                unfocusedLabelColor = Color.LightGray,
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { showSuggestion = it.isFocused }
        )
        if (showSuggestion && matchingCountries.isNotEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 240.dp)
                    .border(
                        width = 2.dp,
                        color = Color(0xFF1DB954),
                        shape = RoundedCornerShape(8.dp)
                    ),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF222222)
                ),shape = RoundedCornerShape(8.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    Modifier.verticalScroll(rememberScrollState())
                ) {
                    val suggestions = matchingCountries.take(20)
                    suggestions.forEachIndexed { idx, country ->
                        Text(
                            text = country,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    searchQuery = country
                                    onValueChange(country)
                                    showSuggestion = false
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            color = Color.White
                        )

                        if (idx != suggestions.lastIndex) {
                            Divider(color = Color.Gray, thickness = 1.dp)
                        }
                    }
                }
            }
        }
    }
}
