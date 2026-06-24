# Similar Filenames Finder

Compares files across `n` directories and outputs groups that are present in **all** directories based on filename similarity (not exact equality).

## Features

- Accepts 2 or more directories.
- Finds similar filenames using a combined Levenshtein + token overlap score.
- Optional `--strip-tags` mode removes all bracket tags from names before comparing.
  - Tag format: `[ ... ]`
- Configurable similarity threshold with `--threshold`.

## Build a runnable JAR

| OS / Shell | Command |
| --- | --- |
| Windows PowerShell | `.\gradlew.bat clean build` |
| Windows cmd | `gradlew.bat clean build` |
| Linux/macOS (bash/zsh) | `./gradlew clean build` |

This creates the JAR in `build/libs/` (for example: `build/libs/similar-filenames-finder-1.0.jar`).

## Usage

```bash
java -jar build/libs/similar-filenames-finder-1.0.jar [--strip-tags] [--threshold <0..1>] <dir1> <dir2> ... <dirN>
```

### Example

```bash
java -jar build/libs/similar-filenames-finder-1.0.jar --strip-tags --threshold 0.75 "D:/media/A" "D:/media/B" "D:/media/C"
```

## Build and test

| OS / Shell | Test | Build |
| --- | --- | --- |
| Windows PowerShell | `.\gradlew.bat test` | `.\gradlew.bat build` |
| Windows cmd | `gradlew.bat test` | `gradlew.bat build` |
| Linux/macOS (bash/zsh) | `./gradlew test` | `./gradlew build` |


