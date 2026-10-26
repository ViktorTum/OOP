# J1 — сервер генерации RSA-ключей

Сервер принимает TCP-подключения, читает ASCII-имя, завершённое нулевым байтом, и
отправляет пару из PKCS#8-приватного ключа и X.509-сертификата. Формат ответа:

```
uint32 keyLength (big endian) | uint32 certificateLength | key DER | certificate DER
```

Одинаковые имена используют одну общую `CompletableFuture`: пока ключ создаётся,
повторные запросы ожидают тот же результат, а не запускают новую генерацию.
Переданное имя записывается в `Subject CN` сертификата буквально (с экранированием,
нужным только для представления X.500).

## Сборка

Требуются JDK 21 и Maven:

```bash
mvn package
```

## Подготовка ключа подписи

```bash
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:4096 -out ca-key.pem
```

Принимаются PEM PKCS#8 и DER PKCS#8 ключи. Зашифрованный PEM не поддерживается.

## Запуск

```bash
java -cp 'target/classes:target/dependency/*' ru.nsu.hoi.keys.KeyServer \
  8080 4 ca-key.pem 'CN=HOI Key Service'
```

Аргументы: `<port> <generator-threads> <signing-key-file> <issuer-DN> [signature-algorithm]`.
Алгоритм по умолчанию — `SHA512withRSA`.

Перед таким запуском для копирования библиотек:

```bash
mvn dependency:copy-dependencies
```

Клиент:

```bash
java -cp 'target/classes:target/dependency/*' ru.nsu.hoi.keys.KeyClient \
  localhost 8080 alice --output alice
```

Опции клиента: `--delay <seconds>` — не считывать ответ указанное время;
`--abort` — закрыть сокет вместо чтения (можно сочетать с `--delay`);
`--output <prefix>` — пути будут `<prefix>.key` и `<prefix>.crt`.

Сервер намеренно раздаёт приватные ключи: это учебный пример и не является
безопасной архитектурой для реальных систем.
