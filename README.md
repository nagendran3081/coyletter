# Coy Letter Generator – Android Advanced

Android Studio project for the Advanced Desktop workflow.

## Features
- Select and upload multiple Word `.docx` reference letters from Android storage.
- Extracts text from `word/document.xml` and uses it to match reference letters against the short data.
- Enter Coy, date, C.No., File Code, Ref and short instructions.
- Generate an editable full letter using an offline template.
- Optional Local AI via Ollama HTTP API.
- Save generated letter as `.docx` using Android's Save As dialog.
- Share/copy generated letter text.

## Build APK with GitHub Actions
1. Create a GitHub repository and upload all files from this project.
2. Go to Actions → Build Coy Letter Generator Android APK → Run workflow.
3. Download the `Coy-Letter-Generator-Android-APK` artifact from the completed run.
4. Extract it and install `app-debug.apk`.

## Local AI connection
The app does not bundle an AI model. For Local AI, run Ollama on a computer in the same Wi-Fi network:
- `ollama pull llama3.2`
- Ensure Ollama is listening on a LAN-accessible address and firewall allows port 11434.
- In the app, enter `http://YOUR-COMPUTER-LAN-IP:11434` and model `llama3.2`.
- For example, replace the example IP in the app with the actual IP address of the computer running Ollama.
- If phone is outside that LAN, use a secure VPN/private network; do not expose Ollama's port directly to the public internet.

## Limitations / notes
- Reference upload currently supports `.docx` only. Old binary `.doc` files must be converted to `.docx`.
- Extracts text paragraphs in the main Word document XML. Complex headers, footers, images, scans, tracked changes and some tables/layout details may not be fully extracted.
- Reference files are kept in app memory for the current app session in this initial version; import again after restarting the app. Do not uninstall before exporting any needed letters.
- Local AI is optional. Without a reachable Ollama service, the offline template still works.
- Always verify names, dates, amounts, references, rules and official facts before signing or dispatching.
