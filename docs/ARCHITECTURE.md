# Arquitetura

```
app ──► compatibility ──► core
   └──────────► native (JNI)  ◄── compatibility
```

**Fluxo de "INICIAR JOGO"**
1. `GameScanner` escolhe o `.exe` principal e `PeAnalyzer` lê cabeçalhos/imports (Kotlin puro, sem conversão).
2. `CompatibilityAdvisor` calcula o status só com fatos verificáveis (arquitetura PE + runtime presente + prefixo criado).
3. `WineLauncher.gamePlan` valida e monta: `libbox64.so <wine64> explorer /desktop=SubDroid,WxH Z:\caminho\jogo.exe`
   com `WINEPREFIX`, `BOX64_LD_LIBRARY_PATH`, `WINEDLLOVERRIDES` (DXVK/áudio), `DXVK_FRAME_RATE`, etc.
4. `NativeBridge.nativeSpawn` (C++) faz `fork`+`execve`, `setsid`, redireciona stdout/stderr para `logs/game.log`.
5. `GameActivity` acompanha o log e o código de saída. Sem servidor gráfico roda em **modo diagnóstico**.

**Papéis:** Box64 traduz instruções x86_64 → ARM64 em tempo de execução; o Wine implementa as APIs do Windows.
Nenhum .exe é convertido. Jogos x86 de 32 bits exigem Wine com WOW64 (campo `wow64` do manifesto do runtime).

`DisplayBackend` é o ponto de extensão para um servidor X11/Wayland e encaminhamento de entrada.
