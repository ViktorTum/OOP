# Task 2.4.1 — OOP checker DSL

Консольное приложение на Java для автоматической проверки задач по ООП по Groovy DSL конфигурации.

## Запуск

1. Отредактируйте `config/oop-checker.groovy`: задачи, группы, студентов, ссылки на репозитории.
2. Запустите проверку:

```bash
./gradlew run --args="test config/oop-checker.groovy" > report.html
```

3. Откройте `report.html` в браузере.

После сборки дистрибутива можно запускать так:

```bash
./gradlew installDist
./build/install/oop-checker/bin/oop-checker test config/oop-checker.groovy > report.html
```

## Что делает программа

- читает Groovy DSL конфиг;
- клонирует или обновляет репозитории студентов через системный `git`;
- для каждой задачи запускает сборку, Javadoc, Checkstyle и тесты;
- читает Gradle/JUnit XML отчеты из `build/test-results`;
- считает баллы за шаги проверки;
- добавляет инженерную активность по количеству коммитов за последние 30 дней;
- переводит итоговый процент в оценку;
- печатает HTML отчет в stdout.

## Важно

Во всех Java файлах пакет:

```java
package ru.nsu.tumilevich;
```

Для работы на компьютере должны быть доступны команды `git` и `bash`/`cmd`. Репозитории студентов должны иметь Gradle wrapper или команды в конфиге нужно заменить на подходящие.
