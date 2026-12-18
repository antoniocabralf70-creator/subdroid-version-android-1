package com.subdroid.app

import android.os.Bundle
import com.subdroid.app.ui.*

class AboutActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val txt = """
SubDroid 0.1.0 — launcher Android ARM64 para jogos Windows.

O QUE É REAL NESTA VERSÃO
• Analisador PE (EXE/DLL, PE32/PE32+, x86/x86_64/ARM64) com relatório de dependências.
• Biblioteca, configurações e controles touch personalizáveis.
• Lançador nativo (C++/JNI) que executa Box64 + Wine e registra o log.
• Box64 compilado do código oficial (ptitSeb/box64) pelo workflow, em modo experimental.

O QUE AINDA NÃO EXISTE
• Servidor gráfico (X11/Wayland) para o Wine: sem ele o jogo não abre janela.
• Wine não é compilado aqui: vem de um pacote de runtime importado pelo usuário.
• Nenhum jogo foi validado. Status "PRONTO PARA TESTE" não significa "funciona".

Jogos de 32 bits exigem um Wine com WOW64 no pacote de runtime.
Binários nunca são convertidos: Box64 traduz instruções x86_64 em tempo de execução e o Wine
fornece as APIs do Windows.

Detalhes: docs/LIMITATIONS.md
""".trimIndent()
        setContentView(scaffold("SOBRE", panel().apply { addView(label(txt, 14f)) }))
    }
}
