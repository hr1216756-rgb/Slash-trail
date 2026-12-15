# Slash Trail (Fabric 26.3)

Port client-side dari addon Bedrock **Slash Trail** (pembuat asli: MINECRAFT-SCPCB).
Saat menebas dengan pedang (kayu, batu, tembaga, besi, emas, berlian, netherite, dan pedang mod di tag pedang), muncul jejak tebasan di sepanjang bilah.

## Build (tanpa komputer)
1. Upload isi folder ini ke repo GitHub baru (file kecil, jauh di bawah 25 MB).
2. Tab **Actions** -> workflow **build** jalan otomatis (atau Run workflow).
3. Unduh artifact **slash-trail-jar**, ambil `slash-trail-1.0.0+mc26.3.jar`.

## Pasang
- Fabric Loader 0.19.5+ dan Fabric API untuk 26.3, lalu jar ke folder `mods`.
- Resource pack `SlashTrail-ResourcePack-26.3.zip` (opsional) untuk mengganti tekstur jejak.

## Config
`config/slash_trail.properties` dibuat otomatis: umur, ukuran, kepadatan, warna, panjang bilah, arah sapuan, first person on/off, dan semua pedang atau hanya tag pedang.
Kalau jejak tidak muncul, cek opsi Video Settings > Particles harus **All**.

## Beda dengan versi Bedrock
- Bedrock menggambar pita 3D dari posisi bone bilah yang tepat. Java tidak punya itu untuk item yang dipegang, jadi posisi bilah dihitung dari rumus animasi serang vanilla (pendekatan), dan pitanya disusun dari partikel.
- Tekstur `ribbon.png` asli ikut disertakan (`textures/trail/ribbon.png`) sebagai referensi; partikel memakai sprite lembut `textures/particle/slash_trail.png`.
