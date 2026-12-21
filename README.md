# Pandora

Uma plataforma modular de gerenciamento de arquivos para Android. O Pandora pretende reunir em um único aplicativo ferramentas para navegar, organizar, visualizar, converter e transferir arquivos, integrar serviços de nuvem e administrar arquivos entre dispositivos autorizados.

> Status: planejamento e estruturação inicial. As funcionalidades descritas neste documento são objetivos do projeto, não recursos já implementados.

## Objetivos

- Gerenciar arquivos do armazenamento interno e cartão SD.
- Reunir ferramentas especializadas em módulos independentes.
- Oferecer ampla compatibilidade de formatos por meio de leitores próprios e bibliotecas integradas.
- Integrar serviços de armazenamento em nuvem.
- Transferir arquivos entre dispositivos próximos.
- Permitir acesso remoto a arquivos de outro dispositivo Pandora, sempre com pareamento, autorização e permissões explícitas.
- Manter uma interface consistente, modular e expansível.

## Módulos planejados

### Tela inicial e gerenciamento
- Armazenamento interno e cartão SD.
- Navegação por pastas e arquivos.
- Lixeira, Favoritos e Configurações.

### Módulos de conteúdo e ferramentas
- **Galeria** — organização e acesso a coleções de imagens.
- **Biblioteca** — livros e quadrinhos, incluindo formatos como EPUB, CBR e CBZ.
- **Reprodutor de Música** — reprodução e organização de áudio.
- **Visualizador de Imagens** — abertura de formatos de imagem comuns e especializados.
- **Reprodutor de Vídeo** — reprodução de formatos de vídeo compatíveis.
- **Conversor** — conversão entre formatos suportados.
- **Compactados** — exploração, compactação e extração de arquivos compactados.
- **Aplicativos** — acesso a aplicativos instalados e gerenciamento de pacotes APK compatíveis.
- **Nuvem** — integração com provedores como Google Drive, MEGA, TeraBox e outros, conforme APIs e condições de cada serviço.
- **Compartilhamento** — envio e recebimento de arquivos pela rede local.
- **Acesso remoto** — navegação e gerenciamento autorizado dos arquivos de outro dispositivo com Pandora.

## Compatibilidade de arquivos

A compatibilidade será ampliada progressivamente. Entre os formatos e famílias de formatos que queremos investigar estão:

- Imagens: JPG, PNG, WEBP, GIF, SVG e PSD.
- Documentos e livros: PDF, TXT, EPUB e formatos de documentos comuns.
- Quadrinhos: CBR e CBZ.
- Áudio e vídeo: MP3, FLAC, WAV, OGG, MP4, MKV e outros formatos compatíveis.
- Compactados: ZIP, 7Z, TAR e RAR, conforme suporte técnico e licenciamento.
- Arquivos de desenvolvimento e projetos: JSON, XML, HTML, CSS, arquivos de projetos RPG Maker e outros formatos especializados.

A extensão não garante, por si só, que um arquivo seja compatível. Cada formato será avaliado quanto a bibliotecas disponíveis, limitações técnicas, segurança e licença. Formatos proprietários ou pouco documentados podem exigir suporte parcial.

## Arquitetura pretendida

O Pandora será desenvolvido de forma modular. A intenção é separar:

- **Aplicativo principal:** inicialização, navegação e integração dos módulos.
- **Sistema de Interface dos Titãs (SIT):** padrões visuais compartilhados, componentes e comportamento da interface.
- **Módulos:** recursos especializados, isolados sempre que possível.
- **Camada de compatibilidade:** identificação de formatos e encaminhamento para leitores, conversores ou bibliotecas adequados.
- **Serviços compartilhados:** acesso a arquivos, permissões, armazenamento, rede, preferências e tarefas em segundo plano.

A arquitetura e as tecnologias finais serão definidas durante a preparação do projeto Android.

## Identidade visual

O Pandora utilizará os padrões do **Sistema de Interface dos Titãs (SIT)**:

- Tema escuro como padrão inicial.
- Paleta carvão, bronze, ouro envelhecido e tons de pergaminho.
- Layout compacto e organizado.
- Componentes e menus consistentes entre módulos.
- Interfaces especializadas podem preservar controles próprios quando isso for melhor para a função.

### Padrões já definidos para a tela inicial

- Armazenamento interno e cartão SD lado a lado.
- Grade de módulos com quatro colunas.
- Sem área de arquivos recentes na tela inicial.
- Barra inferior com Lixeira, Favoritos e Configurações.
- Menu de três pontos pequeno, ancorado no canto.
- Ações de seleção e menus contextuais em painéis inferiores.
- Diálogos de confirmação e operações como descompactação centralizados.

## Segurança e privacidade

- O acesso remoto entre dispositivos exigirá instalação do Pandora nos dois aparelhos, pareamento e autorização explícita no dispositivo acessado.
- As sessões remotas deverão ser encerráveis e revogáveis.
- Transferências e conexões deverão usar mecanismos seguros e autenticação adequada.
- Acesso a arquivos e serviços externos respeitará as permissões do Android e as APIs dos provedores.
- Bibliotecas e projetos de terceiros serão avaliados antes da integração, respeitando suas licenças e condições de distribuição.

## Roadmap inicial

1. Definir arquitetura, estrutura do projeto e padrões SIT.
2. Implementar navegação, armazenamento e gerenciador de arquivos.
3. Desenvolver os módulos de conteúdo e visualização.
4. Adicionar compactação, extração e conversão.
5. Integrar serviços de nuvem.
6. Implementar compartilhamento local.
7. Implementar acesso remoto autorizado.
8. Expandir a compatibilidade de formatos.
9. Testar, otimizar e preparar versões instaláveis.

## Aplicativos e bibliotecas de referência

Aplicativos de referência podem orientar funcionalidades e experiência de uso. Sua inclusão no Pandora dependerá da disponibilidade do código-fonte, compatibilidade técnica, licença e autorização de distribuição. Um APK não equivale ao código-fonte original nem concede automaticamente direito de reutilização.

## Estado do projeto

Este repositório está em fase inicial. Estrutura, documentação técnica, decisões de arquitetura e implementação serão atualizadas conforme o desenvolvimento avançar.
