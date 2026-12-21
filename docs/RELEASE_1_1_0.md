# Pandora 1.1.0 — relatório de build e funcionalidades

## Artefato

- Versão: **1.1.0** (`versionCode 2`)
- Pacote: `com.pandora.app`
- Data da compilação: **2026-12-21T04:47:22Z**
- Arquivo: `Pandora-1.1.0.apk`
- Tamanho: **11.083.342 bytes**
- SHA-256: `a2904500c11fd351ba135b35af7135ea0ce7f49b1123cc15e0ccbcd1555f1ea3`
- Assinatura: chave local de desenvolvimento, DN `CN=Pandora Local Development, OU=Development, O=Pandora, L=Local, ST=Local, C=BR`
- Schemes verificados: APK Signature Scheme v2 e v3
- Android mínimo: API 26; alvo: API 34

A chave privada e o keystore temporário não foram versionados. O APK é instalável em dispositivos compatíveis, mas a assinatura local não substitui uma assinatura de loja.

## Funcionalidades implementadas no código

| Módulo | Estado e operação real |
|---|---|
| SIT e tela inicial | Tema escuro/dourado, componentes compartilhados, cards de volumes montados e grade de módulos. Não há card SD fictício. |
| Explorador | Navegação, busca, ordenação, lista/grade, seleção, nova pasta, renomeação, cópia, movimento, compartilhamento, propriedades, lixeira e criação de ZIP. |
| Storage e SAF | Volumes montados detectados pelo Android, cartão SD quando disponível, acesso alternativo por SAF com persistência e revogação. |
| Pandora Engine | Extensão de arquivo, assinaturas de conteúdo e inspeção interna de ZIP para APK, EPUB, CBZ, XAPK e arquivos genéricos. |
| Galeria e Imagens | Varredura local sem limite artificial, miniaturas, favoritos e visualizador com zoom, movimento, rotação e compartilhamento. |
| Música | Biblioteca local e reprodução em segundo plano com serviço foreground e controles na notificação. |
| Vídeo | Reprodução, controles do sistema, velocidade e retomada da posição. |
| Biblioteca | Listagem de documentos, livros e quadrinhos e leitor CBZ com paginação e progresso salvo. |
| Compactados | Leitura de ZIP/CBZ, extração individual ou completa e criação de ZIP com validação de caminhos. |
| Aplicativos | Pacotes visíveis, informações, inicialização, desinstalação e localização/compartilhamento de APK. |
| Conversor | Imagens para PDF, imagens para CBZ e CBZ para PDF offline. |
| Compartilhamento | Seleção real de arquivos e folha de compartilhamento do Android. |
| Nuvem e acesso remoto | Estados explícitos: nenhum provedor conectado e acesso remoto desativado. |

## Testes e verificações executados

- `./gradlew :app:testDebugUnitTest`: **16 testes, 0 falhas**.
- `./gradlew :app:lintDebug`: **sucesso, sem erros**.
- `./gradlew :app:assembleDebug`: **sucesso**.
- `./gradlew :app:assembleRelease`: **sucesso**.
- `apksigner verify`: **APK assinado e válido com schemes v2/v3**.
- `aapt dump badging`: pacote, versão e SDK confirmados.
- Testes de unidade cobrem Engine, ZIP/ZIP Slip, operações de arquivos, varredura sem limite, múltiplos volumes e rotas especiais.
- Não houve dispositivo Android ou emulador disponível para testes de instrumentação em hardware real; acesso a cartão SD e permissões do sistema devem ser validados em dispositivo.

## Funcionalidades pendentes ou dependentes de implementação futura

- Integrações autenticadas com Google Drive, MEGA, TeraBox, OneDrive e Dropbox.
- Descoberta Wi-Fi direta, recepção de transferência e acesso remoto criptografado entre aparelhos.
- CBR/RAR, 7z e outros compactados que exigem bibliotecas específicas.
- Edição de camadas PSD/IPV.
- Conversão de PDF para imagens e conversões de áudio/vídeo que exigem renderizadores ou codecs.
- Equalizador, edição completa de metadados e suporte avançado a faixas de vídeo.
- Backup de aplicativos e instalação de XAPK com splits.
- Teste de instrumentação em aparelho com cartão SD e pastas protegidas.
