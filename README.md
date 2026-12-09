# DocReader

Leitor de documentos para Android que reúne em um único app a leitura de arquivos que normalmente exigem aplicativos diferentes. O formato é identificado automaticamente e os arquivos recentes ficam em um histórico para retomar a leitura de onde parou.

## Funcionalidades

- **Formatos suportados:** TXT, Markdown, XML e PDF
- **Abrir arquivos:** pelo seletor do Android ou com "Abrir com DocReader" a partir de outros apps
- **Recentes:** histórico de até 30 arquivos, com remoção (e "Desfazer") e botão de limpar
- **Continuidade:** a posição de leitura é salva e restaurada, com o "% lido" nos cards de TXT, Markdown e XML
- **Leitura imersiva:** barras do sistema ocultas e barra superior que some ao rolar
- **Painel de aparência (Aa):** tamanho do texto, fonte (padrão, serifa, mono), espaçamento entre linhas, margens e tema de leitura (auto, claro, sépia, escuro)
- **Busca no documento** com navegação entre resultados
- **Sumário** gerado a partir dos títulos de arquivos Markdown
- **Marcadores** por documento e "Ir para" uma posição em porcentagem
- **Tema claro, escuro ou do sistema**
- **Opção de manter a tela ligada** durante a leitura

## Tecnologias

- Java 11
  - Material Components (Material 3)
- Room (histórico e marcadores)
- [Markwon](https://github.com/noties/Markwon) (renderização de Markdown)
- `androidx.pdf` (leitor de PDF do Jetpack), com leitor alternativo baseado em `PdfRenderer` para aparelhos sem suporte

## Requisitos

- Android 9 (API 28) ou superior
- Android Studio com JDK compatível com o projeto

## Como executar

```
git clone https://github.com/Christopher-m-oliver/DocReader.git
cd DocReader
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Também é possível abrir a pasta no Android Studio e executar o app direto no aparelho ou emulador.

Para rodar os testes unitários:

```
./gradlew test
```

## Estrutura

| Classe | Função |
| --- | --- |
| `MainActivity` | Tela inicial: seleção de arquivos, importação e recentes |
| `ViewerActivity` | Tela de leitura: barras, busca, painéis e progresso |
| `DocumentRenderer` | Interface comum dos leitores de cada formato |
| `TextRenderer` | Leitor de TXT, Markdown e XML |
| `PdfJetpackRenderer` / `PdfFallbackRenderer` | Leitores de PDF |
| `AppDatabase` | Banco Room (recentes e marcadores) |
| `AppPreferences` | Preferências de tema e leitura |

## Limitações conhecidas

- EPUB e ODT ainda não são suportados
- O PDF do Jetpack não salva a posição de leitura
- O leitor de PDF alternativo não tem zoom
- Arquivos de texto são limitados a 2.000.000 de caracteres

## Autor

Christopher Martins de Oliveira
