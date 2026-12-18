# SubDroid

Launcher Android (ARM64) para selecionar jogos Windows e tentar executá-los via **Wine + Box64**.
Primeiro jogo-alvo de teste: **Subnautica** (Unity, PE32+ x86_64, Direct3D 11).

> **Estado honesto:** a base (UI, biblioteca, analisador PE, lançador nativo, build) é real e está implementada.
> O jogo **ainda não abre janela**, porque falta um servidor gráfico (X11/Wayland) para o Wine no Android, e o Wine
> vem de um pacote de runtime importado. Nada foi testado em aparelho. Leia `docs/LIMITATIONS.md`.

## Estrutura

| Pasta | Conteúdo |
|---|---|
| `app/` | Aplicativo Kotlin (telas, tema, controles touch) |
| `core/` | Analisador PE, scanner de jogos, biblioteca, configurações, layout de controles (+ testes JUnit) |
| `compatibility/` | Runtime Wine/Box64, importação de pacote, montagem da linha de comando, status de compatibilidade |
| `native/` | C++/CMake/JNI: lançador de processos (fork/execve) + script que compila o Box64 oficial |
| `icons/`, `assets/`, `tools/` | Ícone original 512 px, branding e gerador dos mipmaps |
| `.github/workflows/buil.yml` | Build: Java 17, SDK, NDK ARM64, CMake, Box64, APK nos Artifacts |
| `docs/` | Arquitetura, formato do pacote de runtime, limitações |

O `build.gradle.kts` da raiz só declara versões de plugins; nenhum código Android está nele.

## Build

Local: JDK 17 + Android SDK 34 + NDK 26.1.10909125 + CMake 3.22.1, então `./gradlew :app:assembleDebug`.
CI: faça push; o APK sai em *Actions → Artifacts → SubDroid-arm64-debug-apk*.
Box64 (opcional/experimental): `bash native/scripts/build_box64.sh` antes do Gradle.

## Dependências

Gradle 8.7 · AGP 8.5.2 · Kotlin 1.9.24 · Java 17 · compileSdk 34 · minSdk 26 · **targetSdk 28** (motivo em LIMITATIONS) ·
commons-compress 1.26.2 · xz 1.9 · Box64 (ptitSeb/box64, MIT) · Wine (LGPL, pacote externo).
