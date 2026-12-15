# Slash Trail (Fabric, Minecraft Java 26.3)

Port addon Bedrock **Slash Trail** (MINECRAFT-SCPCB) ke mod client Fabric.

Di Bedrock jejak digambar sebagai pita 16 segmen dari pangkal dan ujung bilah selama ayunan.
Di Java mod ini menyusun partikel bertekstur `ribbon.png` asli di sepanjang bilah pada tiap irisan ayunan.

Yang disamakan dengan pack aslinya:

- Jejak hanya direkam pada progres ayunan 0,015 sampai 0,88 (sama dengan jendela `attack_time` di animasi Bedrock).
- Tiap titik hilang dalam 0,2 detik (4 tick); lebarnya menyusut mengikuti kurva (1 - t)^2 seperti pita Bedrock.
- Hanya aktif untuk pedang (tag `minecraft:swords`).
- Warna dan kepekatan: putih dengan alpha puncak 166/255, sama dengan `ribbon.png` asli. Sprite partikelnya dibuat lembut (`slash_soft.png`) karena `ribbon.png` berupa persegi rata yang hanya cocok untuk mesh pita, bukan partikel.

## Build

Push ke GitHub, workflow `build-jar.yml` otomatis membuat jar. Ambil di tab Actions, artifact `slash-trail-jar`.

## Konfigurasi

`.minecraft/config/slash_trail.properties` dibuat otomatis saat pertama jalan:
`enabled`, `swords_only`, `first_person`, `first_person_scale`, `lifetime`, `size`, `alpha`, `density`, `substeps`, `color`,
`arm_length`, `blade_start`, `blade_length`, `sweep_start`, `sweep_end`.

Kalau jejak terasa kurang pas dengan posisi pedang, ubah `arm_length`, `blade_start`, `blade_length`, `sweep_start`, `sweep_end`.

## Diagnosis

Di 26.3 status ayunan dibaca lewat refleksi. Jika deteksi gagal, log (`latest.log`) memuat baris `[SlashTrail] deteksi ayunan GAGAL` beserta daftar anggota terkait ayunan.
