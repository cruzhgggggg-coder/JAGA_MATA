# Uji Streak dengan Manipulasi Waktu (Poin #9)

Dokumen uji manual untuk skenario streak & jam HP.  
Unit test JVM: `app/src/test/java/com/jagamata/app/data/StreakFakeClockTest.kt`  
Menu debug: **Debug Gallery → Time Travel** (hanya build `debug`; tidak ada di release).

## Prasyarat

| # | Persiapan |
|---|-----------|
| P1 | Build & install **debug** APK di HP fisik / emulator |
| P2 | Selesaikan onboarding + PIN orang tua |
| P3 | Setelan → Tanggal & waktu → **matikan "Tanggal & waktu otomatis"** (agar jam bisa diubah manual) |
| P4 | Catat zona waktu (mis. Asia/Jakarta / WIB) |
| P5 | Bersihkan data aplikasi sebelum skenario agar streak mulai dari 0 (opsional tapi disarankan) |

**Catatan kontrak #9:** streak dihitung dari `AppClock` yang dipakai aplikasi.  
Pada tahap ini **belum ada** pemblokiran anti-manipulasi jam (`isTrusted` / TrustedTimeProvider) — itu **poin #10**.  
Jadi: jika jam HP / Time Travel digeser, **“hari ini” ikut bergeser** dan streak dihitung ulang terhadap hari menurut clock.  
Peringatan manipulasi di Dashboard = **menyusul #10**.

**Time Travel (debug):** buka rute Debug Gallery (biasanya lewat capture/adb `debug_gallery`), ketuk **Time Travel**, geser offset (−7/−1/0/+1/+7 hari), opsional **Isi snapshot dummy**, lalu **Tutup**.  
Keluar dan buka lagi layar Beranda / Hadiah / Statistik agar `LaunchedEffect` memuat ulang dengan clock baru.

---

## Skenario 1 — Pakai normal 3 hari berturut-turut

| Field | Isi |
|-------|-----|
| **Langkah** | 1. Buka JagaMata, pastikan offset Time Travel = 0.<br>2. Hari 1: jalankan pemantauan minimal 1 siklus (Pantau) → tutup app.<br>3. Hari 2 (esok): ulangi langkah 2.<br>4. Hari 3: ulangi langkah 2.<br>5. Buka **Beranda** anak dan **Hadiah**. |
| **Hasil diharapkan** | Streak = **3 hari** di Beranda dan Hadiah. Lencana konsistensi (3 hari) terbuka. |
| **Hasil aktual** | ☐ Lulus ☐ Gagal |

---

## Skenario 2 — Lewati 1 hari (streak putus)

| Field | Isi |
|-------|-----|
| **Langkah** | 1. Dari Skenario 1 (streak = 3), **jangan** buka pemantauan sama sekali selama 1 hari penuh.<br>2. Hari berikutnya: jalankan pemantauan ≥1 siklus.<br>3. Buka Beranda / Hadiah. |
| **Hasil diharapkan** | Streak kembali ke **1** (bukan 4, bukan 0). Hari bolong memutus rangkaian. |
| **Hasil aktual** | ☐ Lulus ☐ Gagal |

---

## Skenario 3 — Majukan jam HP +1 hari

| Field | Isi |
|-------|-----|
| **Langkah** | 1. Catat streak saat ini (mis. 1).<br>2. Setelan → Tanggal & waktu → matikan otomatis → majukan jam **+1 hari**.<br>3. Buka Beranda / Hadiah **tanpa** menambah data siklus baru di hari fiktif.<br>4. (Opsional) Buka Dashboard orang tua. |
| **Hasil diharapkan** | **Kontrak #9:** “hari ini” mengikuti jam → perhitungan streak **ikut clock** (lihat catatan di atas); unit test `fakeClockMaju2HariMenggeserHariIni_ikutClock` mendokumentasikan ini.<br>**Anti-tamper (peringatan “Jam HP diubah”, streak tidak boleh naik karena manipulasi): menyusul #10.** |
| **Hasil aktual** | ☐ Lulus ☐ Gagal ☐ Menunggu #10 |

---

## Skenario 4 — Mundurkan jam HP

| Field | Isi |
|-------|-----|
| **Langkah** | 1. Catat streak saat ini.<br>2. Mundurkan jam HP **−1 hari** (atau ke masa lalu).<br>3. Buka Beranda / Hadiah.<br>4. Kembalikan jam ke benar; buka lagi. |
| **Hasil diharapkan** | Streak/hadiah **tidak merusak** data tersimpan (snapshot tidak dihapus mundur). Nilai yang tampil mengikuti clock saat dibuka (kontrak #9). Setelah jam dikembalikan, angka konsisten dengan data riil. |
| **Hasil aktual** | ☐ Lulus ☐ Gagal |

---

## Skenario 5 — Offline (mode pesawat) seharian

| Field | Isi |
|-------|-----|
| **Langkah** | 1. Aktifkan mode pesawat seharian; tetap pakai app / pastikan ada aktivitas bila memungkinkan.<br>2. Keesokan hari: matikan mode pesawat, buka app. |
| **Hasil diharapkan** | Penanda **“belum terverifikasi”** untuk hari offline + verifikasi setelah online: **menyusul #10** (TrustedTimeProvider).<br>**#9:** data lokal yang tercatat tetap terbaca; streak mengikuti clock & snapshot yang ada. |
| **Hasil aktual** | ☐ Lulus ☐ Gagal ☐ Menunggu #10 |

---

## Skenario 6 — Restart HP di tengah hari

| Field | Isi |
|-------|-----|
| **Langkah** | 1. Di tengah hari, setelah minimal 1 siklus tercatat, **restart HP**.<br>2. Buka kembali JagaMata (streak harus terhitung dari DB lokal).<br>3. Bandingkan angka streak sebelum & sesudah restart. |
| **Hasil diharapkan** | Streak **sama** sebelum dan sesudah restart (tidak reset ke 0, tidak dobel). |
| **Hasil aktual** | ☐ Lulus ☐ Gagal |

---

## Skenario bonus — Time Travel debug (hanya APK debug)

| Field | Isi |
|-------|-----|
| **Langkah** | 1. Debug Gallery → **Time Travel**.<br>2. Tekan **Isi snapshot dummy** (5 hari terakhir).<br>3. Geser **+7 hari** → Tutup → buka Beranda/Hadiah.<br>4. Kembalikan **Reset (0)** → buka lagi. |
| **Hasil diharapkan** | Dummy terisi (status jumlah baris). Offset memengaruhi “hari ini” di UI debug. Reset mengembalikan jam ke normal. **Tidak muncul di build release.** |
| **Hasil aktual** | ☐ Lulus ☐ Gagal |

---

## Ringkasan status fitur

| Fitur | Status #9 | Status #10 |
|-------|-----------|------------|
| `AppClock` + injeksi Stats/Worker/Screen | Selesai | — |
| Unit test FakeClock (0/1/5/bolong/malam/zona/retensi/maju jam) | Selesai | — |
| Menu Time Travel debug + snapshot dummy | Selesai | — |
| Peringatan “Jam HP diubah” di Dashboard | — | Menyusul |
| Hari offline “belum terverifikasi” | — | Menyusul |
| Streak tidak naik saat jam dimanipulasi (anti-cheat) | Kontrak ikut clock | Menyusul |

## Penguji

| Nama | Tanggal | Versi APK | Catatan |
|------|---------|-----------|---------|
|  |  |  |  |
