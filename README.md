# ThreeDViewing — Praktikum Grafika Komputer (Minggu 12)

Proyek aplikasi grafika komputer 3D berbasis **Java 17**, **Maven**, **LWJGL 3.3.3**, **JOML 1.10.5**, dan **GLSL 330 Core**.

## Identitas Penyusun

- **Nama**: Abdul Jabar Al Ma'sum
- **NIM**: 25050974157
- **Kelas**: 2025E
- **Program Studi**: Pendidikan Teknologi Informasi
- **Universitas**: Universitas Negeri Surabaya (2026)
- **Repositori**: `https://github.com/jabarcihuy/grafikakom3d.git`

## Fitur Utama

1. **Model Pencahayaan Phong & Blinn-Phong** (perbandingan highlight specular berbasis reflection vector vs halfway vector).
2. **Flat & Smooth Shading** (normal permukaan per segitiga vs interpolasi normal per vertex).
3. **Z-Buffer & Back-Face Culling** melalui `HSRManager` (`GL_DEPTH_TEST` dan `GL_CULL_FACE`).
4. **Texture Mapping & Texture Filtering** (tekstur prosedural pola papan catur dengan perbandingan `Nearest` vs `Bilinear Mipmap`).
5. **Real-Time Two-Pass Shadow Mapping** menggunakan `ShadowMapFBO` resolusi `2048x2048` dan PCF 3×3.

## Struktur Proyek

```text
grafikakom3d/
├── pom.xml
├── README.md
├── screenshots/
└── src/main/
    ├── java/com/grafkom/viewing3d/
    │   ├── Camera3D.java
    │   ├── PerspectiveProjection.java
    │   ├── ShaderProgram.java
    │   ├── Mesh3D.java
    │   ├── HSRManager.java
    │   ├── Texture2D.java
    │   ├── ShadowMapFBO.java
    │   ├── Week11ShadingApp.java
    │   └── VisualRealismApp.java
    └── resources/shaders/
        ├── visual_realism.vert
        ├── visual_realism.frag
        ├── shadow_depth.vert
        └── shadow_depth.frag
```

## Cara Menjalankan

Menjalankan aplikasi utama (`VisualRealismApp`):

```bash
mvn compile exec:java
```

Menjalankan aplikasi uji Minggu 11 (`Week11ShadingApp`):

```bash
mvn compile exec:java -Dexec.mainClass=com.grafkom.viewing3d.Week11ShadingApp
```

Menghasilkan ulang tangkapan layar perbandingan ke folder `screenshots/`:

```bash
mvn compile exec:java -Dexec.args="--capture screenshots"
```

## Kontrol Interaktif

- **Drag Mouse Kiri**: Orbit kamera mengelilingi objek
- **Scroll Mouse**: Zoom mendekat / menjauh
- **B**: Ganti Phong / Blinn-Phong
- **F**: Ganti Smooth / Flat Shading
- **Z**: Aktifkan / nonaktifkan Z-Buffer
- **C**: Aktifkan / nonaktifkan Back-Face Culling
- **T**: Aktifkan / nonaktifkan Texture Mapping
- **M**: Ganti Nearest / Bilinear Mipmap Filtering
- **H**: Aktifkan / nonaktifkan Shadow Mapping
- **R**: Reset posisi kamera
- **ESC**: Keluar dari aplikasi
