# MCP server для 1С (Java)

Минимальный MCP-сервер на **Java 21**, **Spring Boot** и **Spring AI MCP**: вызовы HTTP-сервиса опубликованного расширения 1С и полнотекстовый поиск по выгрузке конфигурации (файлы `.bsl`) через **Apache Lucene**.

## Сборка

Требования: JDK 21, Maven 3.9+.

```bash
mvn -q -DskipTests package
```

JAR: `target/mcp-1c-server-0.1.0-SNAPSHOT.jar`.

## Аргументы командной строки

| Аргумент | Описание |
|----------|----------|
| `--base <url>` | Базовый URL HTTP-сервиса 1С (без завершающего `/`). Пример: `http://localhost/demo/hs/mcp1c` |
| `--http-user <name>` | Логин HTTP Basic для опубликованного сервиса 1С (опционально) |
| `--http-password <secret>` | Пароль HTTP Basic (опционально; безопаснее задавать через `APP_ONEC_HTTP_PASSWORD`) |
| `--dump <dir>` | Каталог выгрузки конфигурации (DumpConfigToFiles). Включает инструмент `search_code` |
| `--reindex` | Пересоздать Lucene-индекс в `<dump>/.index` при старте |

Формы записи: `--base=URL`, `--dump=DIR`, `--http-user=…`, `--http-password=…`. Остальные аргументы передаются в Spring Boot как обычно.

Те же параметры можно задать в `application.yml` (`app.onec.http-user` / `http-password`) или переменными окружения `APP_ONEC_HTTP_USER` / `APP_ONEC_HTTP_PASSWORD` (Spring Boot relaxed binding).

## Запуск

```bash
java -jar target/mcp-1c-server-0.1.0-SNAPSHOT.jar --base http://localhost/your-base/hs/service --dump C:\path\to\dump
```

С пересборкой индекса:

```bash
java -jar target/mcp-1c-server-0.1.0-SNAPSHOT.jar --base http://localhost/your-base/hs/service --dump C:\path\to\dump --reindex
```

Логи идут в **stderr**, чтобы не мешать stdio-транспорту MCP.

## HTTP API (ожидаемые контракты)

Сервер вызывает относительно `--base`:

- `GET /metadata` — дерево метаданных (JSON)
- `GET /object/{type}/{name}` — структура объекта
- `GET /form/{ownerType}/{ownerName}/{formName}` — структура формы
- `GET /config` — сведения о конфигурации
- `POST /query` — тело JSON `{"query":"..."}`; на стороне MCP разрешены только запросы, начинающиеся с `SELECT` или `выбрать`

Тело ответов — JSON; перед отдачей в MCP ответы преобразуются в читаемый текст (см. пакет `dev.mcp.onec.format`).

## MCP tools

| Имя | Назначение |
|-----|------------|
| `get_metadata_tree` | Дерево метаданных |
| `get_object_structure` | Структура объекта (`type`, `name`) |
| `get_form_structure` | Структура формы (`ownerType`, `ownerName`, `formName`) |
| `get_configuration_info` | Информация о конфигурации |
| `execute_query` | Только `SELECT` / `выбрать` |
| `search_code` | Поиск по `.bsl`: `query`, `mode` (`smart` \| `exact` \| `regex`), `limit` |

Без `--dump` инструмент `search_code` сообщает, что поиск отключён.

## Пример: Cursor MCP (stdio)

Файл настроек MCP (фрагмент `mcpServers`):

```json
{
  "mcpServers": {
    "1c-mcp-java": {
      "command": "java",
      "args": [
        "-jar",
        "D:\\workspace\\mcp\\mcp-1\\target\\mcp-1c-server-0.1.0-SNAPSHOT.jar",
        "--base",
        "http://localhost/your-db/hs/your_http_service",
        "--dump",
        "C:\\1c\\dump\\Configuration"
      ]
    }
  }
}
```

Для отладки в IDE см. `launch-example.json` в корне проекта.

## Индекс Lucene

- Индексируются только файлы с расширением `.bsl` под каталогом `--dump`.
- Каталог индекса: `<dump>/.index`.
- Чтение файлов: UTF-8, при ошибке — системная кодировка.
- Режим `smart`: `QueryParser` по полю `content`, **BM25Similarity**.
- Режим `exact`: фразовый/терминный запрос Lucene, при отсутствии совпадений — обход файлов с `String.contains`.
- Режим `regex`: `Pattern` по всем `.bsl` (простая реализация).

## Структура пакетов

- `config` — свойства приложения
- `cli` — разбор `--base` / `--dump` / `--reindex`
- `http` — HTTP-клиент к 1С
- `lucene` — индексация и поиск
- `format` — преобразование JSON → текст для ИИ
- `mcp` — регистрация MCP tools
- `query` — проверка `execute_query`
