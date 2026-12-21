# Arquitetura do Pandora

## Camadas

- `sit`: tema escuro/dourado e componentes visuais compartilhados.
- `navigation`: rotas e entrada dos módulos no Compose Navigation.
- `engine`: identificação por extensão e assinatura de conteúdo, com roteamento sugerido.
- `services`: acesso a arquivos, armazenamento, permissões, ZIP, mídia, compartilhamento e conversões.
- `data`: persistências de favoritos, lixeira e preferências.
- `modules`: telas especializadas que consomem os serviços.

## Fluxo de um arquivo

1. O explorador ou uma biblioteca lokaliza o arquivo.
2. O Pandora Engine identifica categoria e módulo sugerido.
3. A tela decide abrir internamente, usando um visualizador do Pandora, ou externamente por `FileProvider`.
4. Operações de escrita usam destinos únicos ou o Seletor de Pastas do Android; não sobrescrevem silenciosamente.
5. Pastas protegidas podem ser abiertas por SAF, com URI persistente e revogação nas Configurações. Rotas usam Base64 URL-safe para preservar caminhos especiais.

## Persistência e segurança

Favoritos, lixeira e preferências ficam em `SharedPreferences`. Itens da lixeira são movidos para o armazenamento privado do aplicativo e podem ser restaurados ou excluídos permanentemente.

A extração de ZIP valida o caminho canônico de cada entrada para evitar escrita fora do destino. O acesso remoto permanece desativado; nenhum túnel público, encaminhador ou servidor aberto é criado pelo projeto.

## Verificação

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```
