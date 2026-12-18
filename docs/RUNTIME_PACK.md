# Pacote de runtime (importado em Configurações)

Arquivo `.tar.xz`, `.tar.gz` ou `.tar` extraído em `files/runtime/`. Estrutura esperada:

```
subdroid-runtime.json     {"name":"...","version":"...","wine_version":"9.x","wow64":false}
wine/bin/wine64           Wine x86_64 (glibc)
wine/lib/...              bibliotecas do Wine (inclui lib/wine/x86_64-unix)
rootfs/...                libs x86_64 glibc (libc, libm, libstdc++, libX11, ...) para o Box64
```

- `wow64: true` só se o Wine foi compilado com WOW64 (necessário para jogos de 32 bits).
- Symlinks e bit de execução são preservados; entradas com `..` são rejeitadas.
- Os caminhos de `BOX64_LD_LIBRARY_PATH` usados pelo app são os de `WineLauncher.baseEnv` e **não foram validados**
  com um runtime real; ajuste lá se o seu pacote usar outra árvore.
