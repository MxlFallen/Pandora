# Pandora

Pandora é uma central modular de gerenciamento de arquivos para Android, com identidade visual escura e dourada definida pelo **Sistema de Interface dos Titãs (SIT)**. O projeto utiliza Kotlin, Jetpack Compose, Material3 e armazenamento local real.

> Status: versão 1.1.0 (versionCode 2), com implementação Android funcional e correções de estabilidade. O explorador, a persistência e vários módulos têm comportamento real; integrações externas, alguns formatos e parte dos reprodutores ainda estão em evolução.

## Compilação

O relatório da versão 1.1.0 está em [Release 1.1.0](docs/RELEASE_1_1_0.md).

Requisitos:

- JDK 17
- Android SDK Platform 34 e Build Tools 34
- Android Studio ou Gradle 8.7

```bash
./gradlew :app:assembleDebug
```

O APK de debug é gerado em `app/build/outputs/apk/debug/app-debug.apk`. Para validar o projeto:

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

O repositório não versiona APKs, chaves de assinatura ou arquivos `local.properties`.

## O que está implementado

### SIT e navegação

- Paleta carvão, bronze e ouro envelhecido com tema escuro fixo.
- Cabeçalho PANDORA, subtítulo, retorno e menu de três pontos.
- Cards, botões, diálogos, listas, grade e barra inferior reutilizáveis.
- Tela inicial com armazenamento principal, cartão SD detectado, grade de módulos e navegação para Lixeira, Favoritos e Configurações.

### Explorador e persistência

- Navegação por pastas, busca, ordenação, modo lista/grade e arquivos ocultos configuráveis, sem limite artificial de itens ou profundidade.
- Acesso aos volumes montados pelo Android, incluindo cartão SD quando presente, sem exibir armazenamento fictício.
- Seleção múltipla com modo dedicado, nova pasta, renomeação sem sobrescrita, cópia e movimento para pastas escolhidas pelo Seletor de Pastas do Android.
- Menus de contexto com abertura, cópia, movimento, renomeação, compactação, extração, compartilhamento, propriedades e exclusão; miniaturas de imagens e vídeos, filtros por tipo e atualização da listagem.
- Acesso alternativo a pastas protegidas por SAF, com permissões persistentes, lista de pastas autorizadas e revogação nas Configurações.
- Compartilhamento e abertura com aplicativos compatíveis por `FileProvider`.
- Favoritos, lixeira com restauração, exclusão permanente e preferências persistidas em `SharedPreferences`.
- Criação de pacotes ZIP a partir da seleção de itens.

### Módulos de conteúdo

- **Galeria e Imagens:** varredura local, miniaturas, busca, favoritos e visualizador com zoom, movimento por arrasto, rotação, informações e compartilhamento.
- **Música:** biblioteca local e reprodutor em segundo plano com serviço em primeiro plano e controles na notificação.
- **Vídeo:** reprodutor interno com controles do sistema, velocidade e retomada da posição.
- **Biblioteca:** listagem de documentos, livros e quadrinhos; leitor CBZ nativo com paginação e progresso salvo. EPUB/PDF abrem com aplicativos compatíveis; CBR exige biblioteca RAR.
- **Compactados:** listagem e leitura de ZIP/CBZ, extração individual ou completa com proteção contra caminhos insegros e criação de ZIP.
- **Aplicativos:** lista de pacotes visíveis, informações, inicialização, desinstalação e localização/compartilhamento de APKs.
- **Conversor offline:** imagens para PDF, imagens para CBZ e CBZ para PDF usando APIs nativas.

### Redes e integrações

- **Compartilhamento:** seleção real de arquivos e folha de compartilhamento do Android.
- **Nuvem:** arquitetura `CloudProvider`/`CloudRegistry` preparada, mas nenhum provedor está conectado.
- **Acesso remoto:** desativado até que pareamento, confirmação, criptografia, permissões, revogação e encerramento de sessão sejam implementados.

## Limitações explícitas

Esta versão não simula funcionalidades ausentes. Entre os pontos ainda pendentes:

- Integrações autenticadas com Google Drive, MEGA, TeraBox, OneDrive e Dropbox.
- Acesso direto irrestrito a pastas protegidas depende da autorização do Android; o Pandora oferece acesso SAF alternativo e revogável.
- Descoberta Wi-Fi direta, recepção de transferência e acesso remoto entre aparelhos.
- CBR/RAR, 7z e outros compactados que exigem bibliotecas específicas.
- Edição de camadas PSD/IPV e conversões que exigem renderizadores ou codecs adicionais.
- Equalizador, edição completa de metadados e suporte avançado a faixas de vídeo.
- Backup de aplicativos e instalação de XAPK com splits.

Os aplicativos de referência mencionados no planejamento não foram copiados e seu código proprietário não foi incorporado.

## Arquitetura

Mais detalhes em [Arquitetura do Pandora](docs/ARCHITECTURE.md).

```text
app/
├── data/       persistência de favoritos, lixeira e preferências
├── engine/     identificação por extensão e assinatura de conteúdo
├── modules/    telas dos módulos e visualizadores
├── navigation/ rotas do Compose Navigation
├── services/   arquivos, armazenamento, permissões, ZIP, mídia e integrações
└── sit/        tema e componentes visuais compartilhados
```

O Pandora Engine identifica o tipo real do arquivo e sugere o módulo responsável. Arquivos ZIP são inspecionados pelo conteúdo interno para distinguir APK, EPUB, CBZ, XAPK e arquivos genéricos. Operações de arquivos são recursivas e validam destinos; extração de ZIP rejeita entradas que tentem sair do diretório de destino.

## Testes

Os 16 testes unitários cobrem:

- categorização e roteamento pelo Pandora Engine;
- preservação de extensões específicas de arquivos baseados em ZIP;
- cópia, movimento, renomeação e criação de nomes únicos;
- extração/criação de ZIP, rejeição de ZIP Slip e proteção contra destino dentro da origem;
- varredura de mais de 400 itens, múltipla raiz e remoção de duplicatas;
- codificação de rotas com caracteres especiais.

## Roadmap

1. Completar leitores EPUB/PDF e metadados de leitura.
2. Expandir compactados e conversões com bibliotecas licenciadas.
3. Implementar compartilhamento Wi-Fi direto com descoberta, progresso e cancelamento.
4. Implementar acesso remoto autorizado com pareamento e criptografia.
5. Adicionar integrações de nuvem mediante APIs e autenticação explícitas.
6. Ampliar testes de instrumentação em dispositivos Android.

## Referências de produto

RS File Manager, Galeria Pro, Music Player, Comibook, Send to TV, iTag e ibis Paint X são referências de experiência. Seu código, recursos e licenças não são incorporados automaticamente ao Pandora.
