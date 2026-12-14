# event-driven-microservices-app

Я прошла курс
[Event-Driven Microservices: Spring Boot, Kafka and Elastic](https://www.udemy.com/course/event-driven-microservices-spring-boot-kafka-and-elasticsearch/)
на платформе Udemy.com.

Курс посвящён созданию приложения, в котором будут взаимодействовать между собой несколько микросервисов
под управлением Spring Cloud, с использованием паттернов Event Sourcing и Event Driven.

![схема приложения](pictures/app-structure.jpg)

С большинством технологий в проекте, я так или иначе уже была знакома. Новыми для меня стали
Keycloak, Kafka Streams, ELK-stack, Prometheus-Grafana, Micrometer-Zipkin.

## technologies

Курс неактуальный, 2020 года (судя по версии Spring Boot 2.3.4). Проходила я его с лета 2025 по осень 2026 года, 
с перерывом на две стажировки. Писала на Java 17 и Spring Boot 3.5.3, меняя библиотеки и технологии на ходу. 
Пришлось помучиться, много гуглить и консультироваться с нейросетями. Ожидала проблем со Spring&nbsp;Cloud 
(там чуть ли не все компоненты кардинально поменялись), но по итогу, на моё удивление, больше всего
проблем было с переходом со Sleuth на Micrometer :smile:. То, что в 2020 году решалось одной библиотекой
и парой настроек, в 2026 году потребовало дополнительных классов и кропотливой настройки. 

По ходу прохождения курса я вела таблицу, какие более новые технологии использовала.

| Что было в курсе | Что я использовала |
|:-:|:-:|
| Java 11 | Java 17 |
| Spring Boot 2.3.4 | Spring Boot 3.5.3 |
| Spring Cloud 2.2.6.RELEASE | Spring Cloud 4.3.0 |
| Spring Boot Build-Image (Buildpacks) | Google Jib Maven Plugin |
| Logback | Log4j2 |
| Apache Httpclient | Apache Httpclient5 |
| Apache Kafka + Zookeeper | Apache Kafka KRaft mode |
| springdoc-openapi-ui | springdoc-openapi-starter-webmvc-ui |
| logstash-logback-encoder<br/>(запись в файл, сбор через Filebeat) | JsonLayout + SocketAppender<br/>(прямая отправка логов по TCP) |
| Sleuth | Micrometer Tracing |

## pre-requisites

Перед запуском микросервисов необходимо развернуть инфраструктуру и настроить Keycloak для аутентификации.

<details>
<summary>Сборка микросервисов</summary>
В терминале, находясь в корневом каталоге проекта, выполнить сборку JAR-файлов и Docker-образов:

```bash
mvn clean install -DskipTests
```

</details>

<details>
<summary>Запуск Docker Compose</summary>
В терминале войти в директорию `docker-compose`, запустить контейнер, содержащий сервисы:

```bash
docker-compose up -d
```

Список запущенных сервисов:
| Сервис | Порт | Назначение |
|:-------|:----:|:-----------|
| config-server | 5007,&nbsp;8888 | Общий сервер конфигураций |
| discovery-service<br/>(2 instances, peer-to-peer) | 5015,&nbsp;8761<br/>5016,&nbsp;8762 | Реестр микросервисов для их динамической регистрации<br/>и обнаружения |
| api-gateway | 5017,&nbsp;9090 | Единая точка входа, маршрутизация, Circuit Breaker и Rate Limiting |
| twitter-to-kafka-service | 5005 | Получение/генерация потока твитов и передача их в Kafka |
| kafka-to-elastic-service | 5006 | Получение твитов из Kafka, их индексация и передача в Elasticsearch |
| elastic-query-service<br/>(2 instances) | 5008,&nbsp;8183<br/>5009, 8185 | Предоставление доступа к твитам через REST-запросы<br/>(блокирующая версия) |
| elastic-query-web-client | 5010,&nbsp;8184 | Предоставление доступа к твитам через UI-интерфейс<br/>(блокирующая версия) |
| ~~elastic-query-service-reactive~~ | ~~5014,&nbsp;8190~~ | Предоставление доступа к твитам через REST-запросы<br/>(реактивная версия) |
| ~~elastic-query-web-client-reactive~~ | ~~5011,&nbsp;8189~~ | Предоставление доступа к твитам через UI-интерфейс<br/>(реактивная версия) |
| kafka-streams-service | 5012,&nbsp;8187 | Получение твитов из Kafka, подсчёт частотности слов,<br/>передача результата в Kafka |
| analytics-service | 5013,&nbsp;8188 | Получение из Kafka результатов подсчёта слов,<br/>сохранение их в PostgreSQL |

> **Примечание:** Реактивные реализации `elastic-query-service-reactive` и `elastic-query-web-client-reactive` 
присутствуют в репозитории, но по умолчанию отключены при запуске контейнеров (profiles: ["disabled"]), чтобы снизить 
потребление оперативной памяти при локальном развёртывании.

Список запущенной инфраструктуры:
| Сервис | Порт | Назначение |
|:-------|:----:|:-----------|
|Kafka Brokers | 9091-9093 | Брокеры сообщений |
| Schema Registry | 8181 | Реестр схем Avro |
| Elasticsearch | 9200 | NoSQL база данных для поиска и аналитики |
| Postgres | 5433 | База данных для Keycloak |
| Keycloak | 8080 | Сервер аутентификации |
| Redis | 6379 | NoSQL in-memory база данных<br/>для хранения счётчиков Rate Limiter из `api-gateway` |
| Logstash | 5001,&nbsp;9600 | Сбор, парсинг и отправка логов в Elasticsearch |
| Kibana | 5601 | Веб-интерфейс для централизованного просмотра и анализа логов |
| Prometheus | 9094 | Сбор метрик микросервисов |
| Grafana | 3000 | Визуализация метрик из Prometheus |
| Zipkin | 9411 | Распределённая трассировка запросов |
</details>

## twitter-to-kafka-service

Микросервис предназначен для получения потока твитов из социальной сети X (ex-Twitter) по заданным ключевым
словам. Работает как kafka-producer, отправляет полученные/сгенерированные твиты в топик `twitter-topic`.

Поработать с настоящим потоком твитов мне так и не удалось. Я зарегистрировала аккаунт разработчика в
X, но, как оказалось, с 2023 года на бесплатном аккаунте получение стриммингового потока
недоступно. Ни с помощью библиотеки `twitter4j-stream`, ни с помощью класса `TwitterV2StreamHelper`,
написанного мною по аналогии с репозиторием `Twitter V2 API` от самих разработчиков Twitter :angry:
Единственное, что мне удалось получить, это десяток твитов через одноразовый REST-запрос в Postman.
Минимальный базовый тарифный план, на котором доступен стримминговый поток твитов, стоит 175-200$/месяц.

Тем не менее, классы и конфигурации я сохранила:

- класс `TwitterKafkaStreamRunner` работает на основе библиотеки `twitter4j-stream`. Для организации
  стримминга твитов следует поместить в папку resources конфигурационный файл `twitter4j.properties`.
  Ключи и токены нужно сгенерировать в аккаунте разработчика. Пример файла:

```properties
debug=true
oauth.consumerKey=*********************
oauth.consumerSecret=******************************************
oauth.accessToken=**************************************************
oauth.accessTokenSecret=******************************************
```

- класс `TwitterV2KafkaStreamRunner` работает на основе класса `TwitterV2StreamHelper`. В этом случае
  для организации стримминга твитов не нужен отдельный файл конфигурации, достаточно настроек в
  `application.yaml`. Но потребуется BearerToken, который также генерируется в аккаунте разработчика.

- класс `MockKafkaStreamRunner` генерирует поток псевдотвитов, собираемых из набора слов с добавлением
  одного случайно выбранного ключевого слова.

## kafka-to-elastic-service

Микросервис получает потоки твитов, индексирует их и сохраняет в Elasticsearch (индекс `twitter-index`).
Работает как kafka-consumer, принимает твиты из топика `twitter-topic`.

## elastic-query-services & elastic-query-web-clients

Серверные микросервисы предоставляют доступ к содержимому индекса `twitter-index` по запросу:

- модуль `elastic-query-service` реализован с использованием традиционного (блокирующего) подхода.  
  Базовый URL: `http://localhost:8183/elastic-query-service`.
- модуль `elastic-query-service-reactive` реализован в реактивном (неблокирующем) стиле.  
  Базовый URL: `http://localhost:8190/elastic-query-service-reactive`.

| Функция                                 | Описание                                                                      |       Блокирующая версия        |        Реактивная версия        |
|:----------------------------------------|:------------------------------------------------------------------------------|:-------------------------------:|:-------------------------------:|
| Авторизация                             | Доступ к API                                                                  | :lock:&nbsp;Keycloak&nbsp;(JWT) | :unlock:&nbsp;Не&nbsp;требуется |
| GET `/documents`                        | Получение всех твитов                                                         |       :white_check_mark:        |               :x:               |
| GET `/documents/{id}`                   | Получение твита по id                                                         |       :white_check_mark:        |               :x:               |
| POST&nbsp;`/documents/by‑text`          | Поиск твитов по тексту. <br/> Пример запроса JSON: <br/> `{ "text": "java" }` |       :white_check_mark:        |       :white_check_mark:        |
| Swagger&nbsp;UI&nbsp;`/swagger‑ui.html` | Интерактивная документация                                                    |       :white_check_mark:        |               :x:               |

Клиентские микросервисы предоставляют минималистичный UI-интерфейс для поиска твитов по тексту:

- модуль `elastic-query-web-client` - блокирующий, Spring MVC.  
  Базовый URL: `http://localhost:8184/elastic-query-web-client`.
- модуль `elastic-query-web-client-reactive` - реактивный, Spring WebFlux.  
  Базовый URL: `http://localhost:8189/elastic-query-web-client-reactive`.

| Страница             | Описание                                   |        Блокирующая версия         |   Реактивная версия   |
|:---------------------|:-------------------------------------------|:---------------------------------:|:---------------------:|
| `/home`              | Авторизация и/или вход на главную страницу |  :lock:&nbsp;Keycloak&nbsp;(JWT)  | :unlock: Не требуется |
| `/documents/by‑text` | Поиск твитов по тексту                     |        :white_check_mark:         |  :white_check_mark:   |
| `/error`             | Обработка ошибок                           |        :white_check_mark:         |  :white_check_mark:   |                                                                              

В качестве механизма аутентификации используется Keycloak (OAuth2 Resource Server). Для проверки
работоспособности можно использовать учётные записи, заранее добавленные в реалм `twitter-service-realm`:

| Пользователь                        | Пароль                | Доступ        |
|:------------------------------------|:----------------------|:--------------|
| :bust_in_silhouette: app_user       | :key: user-pass123    | Базовый       |
| :bust_in_silhouette: app_super_user | :key: super-secure456 | Расширенный   |
| :bust_in_silhouette: app_admin      | :key: admin-master789 | Администратор |

Пример получения JWT-токена в Keycloak для выполнения REST-запросов:

```bash
curl -X POST "http://localhost:8080/realms/twitter-service-realm/protocol/openid-connect/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password" \
  -d "client_id=elastic-query-service" \
  -d "client_secret=0KvJQVvwKidvs6f5jFGSGkRmz7/QpLnRx2t1wzX5ubg=" \
  -d "username=app_super_user" \
  -d "password=super-secure456"
```

Из ответа необходимо взять поле `access token` и передать его в заголовке:

```bash
curl -X POST "http://localhost:8183/elastic-query-service/documents/by-text" \
  -H "Authorization: Bearer <access_token>" \
  -H "Content-Type: application/json" \
  -d '{"text": "java"}'
```

Для входа в UI-интерфейс нужно открыть его в браузере и нажать кнопку <b>Login</b>, затем ввести логин
и пароль одной из учётных записей на странице авторизации Keycloak.

Видео (.gif) работы UI выложу позже, когда проект будет закончен.

## kafka-streams-service

Микросервис предназначен для потоковой обработки твитов. Работает как Kafka Streams приложение. Параллельно
с `kafka-to-elastic-service` принимает твиты из топика `twitter-topic`, подсчитывает частоту встречаемости
слов и передаёт результат в топик `twitter-analytics-topic`.

## analytics-service

Микросервис получает результаты подсчёта слов из топика `twitter-analytics-topic`, трансформирует Avro-модели
в JPA-сущности и сохраняет в базу данных PostgreSQL. Работает как kafka-consumer. Для каждого слова
сохраняется его последнее количество вхождений и дата записи.

Полученные данные используются в блокирующей версии приложения на странице поиска твитов по
тексту<br/>`http://localhost:8184/elastic-query-web-client/documents/by‑text`:
<br/>над списком результатов выводится отдельная строка с общим количеством вхождений этого слова.

## config-server

Микросервис является сервером общих конфигураций для остальных микросервисов. Традиционно при работе со
`spring-cloud-config-server` используется удалённый приватный git-репозиторий на GitHub/GitLab/BitBucket,
в котором хранятся сами файлы с общими настройками для микросервисов проекта.

Но на моём бесплатном аккаунте на GitHub единственный доступный приватный репозиторий уже занят -
как раз-таки репозиторием с конфигурациями `spring-cloud-config-server` для другого проекта на`Spring Cloud`
:slightly_smiling_face:    Поэтому в качестве репозитория я использую директорию (не модуль!)
`config-server-repository`.

Чтобы сделать из директории git-репозиторий, нужно перейти внутрь этой директории в терминале и выполнить
следующие команды:

```bash
git init
git status
git commit -am "Initial commit"
git branch -M main
git update-ref refs/remotes/origin/main refs/heads/main
```

Если впоследствии вносятся какие-либо изменения внутри git-репозитория, то для их применения нужно выполнить
в терминале команды:

```bash
git add .
git commit -m "Add new configs"
```

## discovery-service

Реестр микросервисов на базе Netflix Eureka. При запуске приложения основные рабочие микросервисы автоматически 
регистрируются в нём, благодаря чему они могут находить друг друга по имени без жёсткой привязки к IP-адресам и
портам.