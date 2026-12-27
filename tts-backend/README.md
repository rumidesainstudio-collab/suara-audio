# Backend Google Cloud Text-to-Speech

Backend ini mengubah teks menjadi MP3 melalui Google Cloud Text-to-Speech. Kunci API hanya dibaca dari Secret Manager ke environment server; jangan masukkan kunci API ke `index.html`, `tts-config.js`, atau repository.

## Siapkan Google Cloud

1. Buat project di [Google Cloud Console](https://console.cloud.google.com/) dan aktifkan billing.
2. Pilih project tersebut, lalu aktifkan **Cloud Text-to-Speech API**, **Cloud Run**, **Cloud Build**, **Artifact Registry**, dan **Secret Manager**.
3. Buat API key di **APIs & Services → Credentials**. Batasi key hanya untuk **Cloud Text-to-Speech API**.
4. Di **Security → Secret Manager**, buat secret bernama `google-tts-api-key` dan simpan API key tadi sebagai secret value. Jangan mengirim key melalui chat atau menyimpannya di Git.

## Deploy ke Cloud Run

Pasang Google Cloud CLI dan login terlebih dahulu. Ganti `PROJECT_ID` dengan ID project Anda, lalu jalankan:

```sh
gcloud config set project PROJECT_ID
gcloud services enable texttospeech.googleapis.com run.googleapis.com cloudbuild.googleapis.com artifactregistry.googleapis.com secretmanager.googleapis.com
```

Berikan akses baca secret ke service account runtime Cloud Run. Untuk service account Compute Engine default:

```sh
gcloud auth login
gcloud config set project PROJECT_ID
PROJECT_NUMBER=$(gcloud projects describe PROJECT_ID --format='value(projectNumber)')
gcloud secrets add-iam-policy-binding google-tts-api-key \
  --member="serviceAccount:${PROJECT_NUMBER}-compute@developer.gserviceaccount.com" \
  --role="roles/secretmanager.secretAccessor"
```

Deploy backend dari folder `tts-backend`:

```sh
cd tts-backend
gcloud run deploy suara-audio-tts \
  --source . \
  --region asia-southeast2 \
  --allow-unauthenticated \
  --max 2 \
  --set-secrets GOOGLE_TTS_API_KEY=google-tts-api-key:latest \
  --set-env-vars ALLOWED_ORIGIN=https://rumidesainstudio-collab.github.io
```

Cloud Run akan menampilkan URL service, misalnya `https://suara-audio-tts-xxxxx-an.a.run.app`. Uji endpoint health dengan membuka `<URL_SERVICE>/health`.

## Hubungkan website

Edit `tts-config.js` di folder utama repository dan isi URL endpoint backend:

```js
window.SUARA_TTS_API_URL = "https://URL_SERVICE_ANDA/synthesize";
```

Commit dan push perubahan itu ke branch `main`. Setelah Pages selesai build, tombol **Generate & Putar Suara** dan **Unduh MP3** akan memakai backend Google TTS.

Layanan ini dapat diakses publik agar GitHub Pages dapat memanggilnya. Backend membatasi teks maksimal 5.000 karakter dan permintaan per alamat IP, tetapi batas tersebut bukan pengganti autentikasi/anti-penyalahgunaan tingkat produksi. Batasi API key hanya untuk Text-to-Speech API, atur kuota dan billing alerts di Google Cloud, serta pantau pemakaian Cloud Run dan TTS.
