# Limitações conhecidas (leia antes de testar)

1. **Sem servidor gráfico.** O Wine precisa de X11/Wayland. Nenhum está integrado (`NoDisplayBackend`). O processo roda
   em modo diagnóstico (sem janela) e a entrada touch não é encaminhada a lugar nenhum. É o maior item faltante.
2. **Wine não é compilado no CI.** Compilar Wine é um build x86_64/glibc de horas; o app espera um pacote de runtime.
3. **Box64 em bionic é experimental.** O workflow compila o Box64 oficial com o NDK (`continue-on-error`). Um Box64 bionic
   executando um Wine glibc exige loader/rootfs glibc compatível; projetos como Winlator resolvem isso com um rootfs próprio.
   Pode ser necessário trocar a estratégia (Box64 glibc + loader no rootfs).
4. **targetSdk 28.** A partir do Android 10 (targetSdk 29+) o SELinux bloqueia `exec` de arquivos em `/data`. O Box64 vai
   como `libbox64.so` em `nativeLibraryDir` (permitido) e o targetSdk 28 mantém acesso legado ao armazenamento. Impede
   publicação na Play Store; Android 14+ mostra aviso de app antigo.
5. **Jogos 32 bits** só com Wine WOW64 no runtime.
6. **Subnautica** (D3D11) precisa de DXVK + driver Vulkan funcional no aparelho (Mali/Adreno variam muito) e ~4 GB de RAM livres.
7. **Nada foi validado em aparelho.** Os valores de ambiente do Box64/Wine seguem a documentação, sem teste.
8. O build Gradle/NDK não pôde ser executado onde este projeto foi escrito (sem acesso ao SDK Android); o CI é a primeira compilação.
   Erros de compilação ainda podem aparecer e devem ser corrigidos a partir do log do Actions.
9. Qualidade/FPS usam `DXVK_CONFIG`/`DXVK_FRAME_RATE`: só valem com DXVK instalado no prefixo (o app não instala DXVK).
