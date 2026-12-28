# Coy Letter Generator – Android Advanced v1.2

## Changes in v1.2
- Uses the user's supplied photograph as the Android launcher app icon.
- Reference library accepts legacy Word `.doc`, modern Word `.docx`, and text-based PDF `.pdf`.
- `.doc` text is extracted with Apache POI HWPF.
- `.docx` text is extracted using Android XmlPullParser.
- PDF text is extracted with PDFBox-Android.
- Generated letters can be saved as Word `.docx` or PDF `.pdf`.

## Important format notes
- `.doc` means the older binary Microsoft Word format. `.docx` is the newer Office Open XML format.
- PDF upload extracts selectable text. Scanned/image-only PDFs need OCR and are not supported in this build.
- Reference uploads are held in app memory for the current session; upload them again after restarting the app.
- PDF export creates a clean text-based PDF. It does not reproduce the exact original Word page layout, logos, seals, signatures, headers or footers.
- DOCX export creates a basic editable Word document.
- Always review official letter facts, names, dates, references and amounts before signing or dispatching.

## Build APK with GitHub Actions
1. Upload all files and folders from this project to your GitHub repository (replace old project files).
2. Ensure `.github/workflows/main.yml` is included.
3. Open GitHub → Actions → Build Coy Letter Generator Android APK → Run workflow.
4. Download the `Coy-Letter-Generator-Android-APK` artifact from the completed run and install `app-debug.apk`.

## Dependencies
- Android Gradle Plugin 8.7.3 / Gradle 8.9 / Java 17
- Apache POI 5.2.5 (legacy `.doc` reading)
- PDFBox-Android 2.0.27.0 (PDF text extraction)

## Local AI
The app does not bundle an AI model. Ollama is optional. Keep it on a trusted private network; do not expose port 11434 directly to the public internet.
