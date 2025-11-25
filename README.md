# BAB 9 - CAMERAX: FOTO & PRATINJAU DENGAN CAMERAX

## Deskripsi Proyek
Aplikasi **KameraKu** adalah implementasi lengkap CameraX untuk mengambil foto dengan fitur-fitur modern seperti:
- Live camera preview
- Capture foto dengan ImageCapture
- Toggle flash/torch
- Switch antara kamera depan dan belakang
- Thumbnail foto terakhir yang diambil
- Penyimpanan foto ke MediaStore (scoped storage)

## Fitur Aplikasi

### 1. Runtime Permission Management
- Meminta izin kamera saat runtime menggunakan `ActivityResultContracts.RequestPermission()`
- UI informatif saat izin ditolak dengan tombol untuk meminta izin ulang
- Validasi status izin sebelum mengakses kamera

### 2. Camera Preview
- Menggunakan `PreviewView` yang diintegrasikan dengan Jetpack Compose melalui `AndroidView`
- Scale type: `FILL_CENTER` untuk preview yang optimal
- Lifecycle-aware: kamera otomatis dilepas saat app di background

### 3. Image Capture
- Mode capture: `CAPTURE_MODE_MINIMIZE_LATENCY` untuk performa optimal
- Penyimpanan otomatis ke folder `Pictures/KameraKu`
- Nama file: `IMG_[timestamp].jpg`
- Format: JPEG dengan MIME type yang benar

### 4. Orientasi & Rotasi
- Target rotation disesuaikan dengan orientasi display
- EXIF metadata tersimpan dengan benar
- Foto tampil benar di galeri meski diambil dalam orientasi berbeda

### 5. Fitur Tambahan (Opsional)
- **Flash/Torch Toggle**: Mengaktifkan/menonaktifkan lampu flash kamera
- **Camera Switch**: Beralih antara kamera belakang dan depan
- **Thumbnail Preview**: Menampilkan foto terakhir yang diambil

## Struktur Proyek

```
app/src/main/java/com/example/bab9_camerax/
├── MainActivity.kt          # Activity utama dengan CameraScreen composable
├── CameraUtils.kt          # Utility functions untuk CameraX
└── ui/theme/              # Theme configuration
```

## Dependencies

### CameraX Libraries (v1.3.4)
```kotlin
implementation("androidx.camera:camera-core:1.3.4")
implementation("androidx.camera:camera-camera2:1.3.4")
implementation("androidx.camera:camera-lifecycle:1.3.4")
implementation("androidx.camera:camera-view:1.3.4")
```

### Image Loading
```kotlin
implementation("io.coil-kt:coil-compose:2.5.0")
```

## Permissions

### AndroidManifest.xml
```xml
<uses-permission android:name="android.permission.CAMERA" />
<uses-feature android:name="android.hardware.camera.any" />
```

### Runtime Permission
- `CAMERA`: Wajib diminta saat runtime (Android 6.0+)
- Tidak memerlukan `WRITE_EXTERNAL_STORAGE` karena menggunakan MediaStore

## Arsitektur CameraX

### Use Cases
1. **Preview**: Menampilkan live feed kamera ke PreviewView
2. **ImageCapture**: Mengambil foto dan menyimpannya

### Komponen Utama
- **ProcessCameraProvider**: Mengelola lifecycle kamera
- **CameraSelector**: Memilih kamera (depan/belakang)
- **Preview**: Stream preview ke surface
- **ImageCapture**: API untuk capture foto
- **PreviewView**: View untuk menampilkan preview

## Alur Kerja Aplikasi

### 1. Inisialisasi
```kotlin
LaunchedEffect(Unit) {
    // Cek permission
    hasCameraPermission = ContextCompat.checkSelfPermission(...)
    
    if (!hasCameraPermission) {
        permissionLauncher.launch(Manifest.permission.CAMERA)
    }
}
```

### 2. Setup Camera
```kotlin
LaunchedEffect(hasCameraPermission, previewView, isBackCamera) {
    if (hasCameraPermission && previewView != null) {
        val provider = getCameraProvider(context)
        val preview = Preview.Builder().build()
        val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
        val imageCapture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setTargetRotation(...)
            .build()
        
        provider.unbindAll()
        camera = provider.bindToLifecycle(lifecycleOwner, cameraSelector, preview, imageCapture)
    }
}
```

### 3. Capture Photo
```kotlin
fun takePhoto(context: Context, imageCapture: ImageCapture, ...) {
    val contentValues = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, "IMG_${System.currentTimeMillis()}.jpg")
        put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/KameraKu")
    }
    
    val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
    val outputOptions = ImageCapture.OutputFileOptions.Builder(contentResolver, uri, contentValues).build()
    
    imageCapture.takePicture(outputOptions, executor, callback)
}
```

## Penyimpanan Media (MediaStore)

### Scoped Storage
Aplikasi menggunakan MediaStore API untuk menyimpan foto tanpa memerlukan `WRITE_EXTERNAL_STORAGE`:

1. **Buat ContentValues** dengan metadata foto
2. **Insert ke MediaStore** untuk mendapat URI
3. **Tulis data** melalui ContentResolver
4. Foto otomatis muncul di galeri

### Lokasi Penyimpanan
```
Pictures/KameraKu/IMG_[timestamp].jpg
```

## Penanganan Orientasi

### Target Rotation
```kotlin
imageCapture.targetRotation = previewView.display?.rotation ?: Surface.ROTATION_0
```

### EXIF Orientation
- CameraX otomatis menyimpan informasi rotasi di EXIF metadata
- Aplikasi galeri akan menampilkan foto dengan orientasi yang benar
- Tidak perlu rotasi manual bitmap

## Fitur Flash/Torch

### Toggle Torch
```kotlin
camera.cameraControl.enableTorch(true/false)
```

- Torch mode: nyala terus menerus
- Flash mode: hanya saat capture (bisa diset di ImageCapture)

## Switch Kamera

### Implementasi
```kotlin
val cameraSelector = if (isBackCamera) {
    CameraSelector.DEFAULT_BACK_CAMERA
} else {
    CameraSelector.DEFAULT_FRONT_CAMERA
}

provider.unbindAll()

camera = provider.bindToLifecycle(lifecycleOwner, cameraSelector, preview, imageCapture)
```

## UI Components

### Permission Denied Screen
- Icon kamera besar
- Teks informatif
- Tombol "Berikan Izin Kamera"

### Camera Screen
- **Top Bar**: Flash toggle (kiri), Camera switch (kanan)
- **Center**: Camera preview fullscreen
- **Bottom Bar**: 
  - Thumbnail foto terakhir (kiri)
  - Tombol capture (tengah, besar)
  - Spacer untuk simetri (kanan)

## Troubleshooting

### Preview Hitam
- **Penyebab**: Izin tidak granted atau emulator tidak support kamera
- **Solusi**: Gunakan perangkat fisik atau emulator dengan kamera virtual

### Foto Tidak Muncul di Galeri
- **Penyebab**: MediaStore belum diindeks
- **Solusi**: Tunggu beberapa saat atau restart galeri app

### Rotasi Salah
- **Penyebab**: Target rotation tidak diset
- **Solusi**: Set `imageCapture.targetRotation` sesuai display rotation

### Crash Saat Switch Kamera
- **Penyebab**: Tidak unbind use case sebelum bind ulang
- **Solusi**: Panggil `provider.unbindAll()` sebelum bind

### Torch Tidak Berfungsi
- **Penyebab**: Kamera depan biasanya tidak punya flash
- **Solusi**: Cek capability kamera atau disable toggle di kamera depan

## Testing Checklist

### Functionality
- Izin kamera diminta saat pertama kali
- Preview kamera tampil dengan benar
- Foto tersimpan ke Pictures/KameraKu
- Thumbnail update setelah capture
- Toast muncul saat foto tersimpan
- Flash toggle berfungsi (kamera belakang)
- Switch kamera berfungsi (depan/belakang)

### Orientasi
- Foto portrait tampil benar di galeri
- Foto landscape tampil benar di galeri
- EXIF rotation tersimpan dengan benar

### Edge Cases
- Izin ditolak: UI informatif muncul
- Izin granted setelah ditolak: kamera langsung aktif
- App masuk background: kamera dilepas
- App kembali foreground: kamera aktif kembali
- Rotasi device saat preview: preview menyesuaikan

## Hasil Percobaan

### 1. Kualitas & Ukuran File
- **Mode**: CAPTURE_MODE_MINIMIZE_LATENCY
- **Format**: JPEG
- **Ukuran**: Tergantung resolusi kamera device
- **Kecepatan**: Optimal untuk penggunaan real-time

### 2. Orientasi & EXIF
- Metadata EXIF menyimpan informasi rotasi
- Galeri menampilkan foto dengan orientasi yang benar
- Tidak ada distorsi atau rotasi manual diperlukan

### 3. Rasio Aspek
- Preview: FILL_CENTER mencegah distorsi
- Capture: Mengikuti rasio native sensor kamera
- Tidak ada cropping atau stretching

### 4. Penyimpanan
- Lokasi: `Pictures/KameraKu/`
- Format nama: `IMG_[timestamp].jpg`
- Tidak memerlukan WRITE_EXTERNAL_STORAGE
- Langsung muncul di galeri (setelah indeks)

## Kesimpulan

Aplikasi KameraKu berhasil mengimplementasikan semua requirement dari modul praktikum:

1. Arsitektur CameraX dengan Preview dan ImageCapture
2. Runtime permission management yang aman
3. Live camera preview dengan lifecycle-aware
4. Capture dan simpan foto ke MediaStore
5. Penanganan orientasi dan rotasi yang benar
6. Fitur opsional: flash toggle dan camera switch

### Keunggulan CameraX
- **Konsisten**: Bekerja sama di berbagai device
- **Lifecycle-aware**: Otomatis manage resource
- **Simple**: API yang mudah dipahami
- **Modern**: Mendukung scoped storage
- **Performant**: Optimasi untuk kecepatan dan kualitas


