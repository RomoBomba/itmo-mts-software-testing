# Тестирование учебного магазина 1.0.0

В ветке `final-project` реализованы 10 сценариев на четырёх уровнях. Требования, риски, результаты и ограничения собраны в [REPORT.md](REPORT.md).

## Сохранённые результаты

[Итоговый отчёт](REPORT.md) · [Сводки full и smoke](evidence/regression) · [JUnit XML и данные Allure](evidence/runs) · [Исследование](evidence/exploration/README.md) · [Нагрузка](evidence/load)

В [результатах CI с контролируемым падением](evidence/runs/ci-failure) и [успешного CI](evidence/runs/ci-full) сохранены SHA, адрес запуска, сводка и JUnit XML. Оригинальные архивы в GitHub Actions имеют ограниченный срок хранения.

Для публикации JUnit XML объединены по прогонам. Из копий удалены системные свойства, вывод консоли и диагностические сообщения потоков вывода. Названия проверок, время, результаты и причины падений сохранены. Для локальных full и smoke сохранены файлы Allure `*-result.json` без меток компьютера и потока.

Чтобы посмотреть сохранённый Allure без повторного запуска тестов, выполните в PowerShell из корня проекта следующие команды. В первой строке выберите `full1`, `full2` или `smoke`.

```powershell
$run = "full2"
$results = (Resolve-Path "evidence/runs/$run/allure-results").Path
mvn allure:report "-Dallure.results.directory=$results"
jwebserver -p 8000 -d (Resolve-Path "target/site/allure-maven-plugin").Path
```

После сообщения об успешной генерации откройте `http://127.0.0.1:8000/`. Для остановки сервера нажмите Ctrl+C.

## Подготовка

Локальные прогоны выполнены на Windows 11 с Eclipse Temurin 21.0.7 и Maven 3.9.6. Версии Playwright 1.56.0, H2 2.3.232 и остальных зависимостей закреплены в `pom.xml`. Все команды запускаются из корня проекта. В терминале должны быть доступны `java` и `mvn`.

```powershell
java -version
mvn -version
mvn -B -ntp test-compile
mvn -B -ntp exec:java "-Dexec.mainClass=com.microsoft.playwright.CLI" "-Dexec.args=install chromium"
java tools/RunChecks.java preflight
```

В Linux для установки Chromium вместе с системными зависимостями используется `"-Dexec.args=install --with-deps chromium"`. Первый запуск требует доступа к сети. Preflight проверяет окружение тремя техническими тестами.

## Запуск тестов

```powershell
java tools/RunChecks.java full
java tools/RunChecks.java smoke
java tools/RunChecks.java failure
```

- `full` проверяет наличие всех 10 ID и отсутствие ошибок и пропусков. Вместе с двумя наборами данных UT02 и тремя техническими тестами получается 14 исполнений.
- `smoke` выбирает UT02, API03 и UI01 по тегу. UT02 выполняется дважды.
- `failure` задаёт `demo.fail=true` на один прогон. Ожидается единственное падение `EnvironmentTest.pipelineSignal` и ненулевой код завершения. Для возврата к обычному режиму запустите `full`.

Для отладки отдельного класса подойдёт `mvn test "-Dtest=UnitStudentTest"`. Интеграционные тесты поднимают собственный HTTP-сервер и базу H2. Запускать приложение вручную перед тестами не требуется.

Каждый вызов RunChecks выполняет `mvn clean test` с параметрами выбранного режима и сохраняет результаты в отдельный каталог `artifacts/<режим>_<время>/`. Там находятся `summary.properties`, логи, JUnit XML в `surefire-reports/`, исходные данные Allure в `allure-results/` и HTML в `site/allure-maven-plugin/`. Для просмотра последнего прогона используйте `mvn allure:serve`. Для уже распакованного архива можно открыть каталог отчёта через локальный HTTP-сервер JDK 21, например `jwebserver -p 8000` из каталога с `index.html`. Остановка  Ctrl+C.

## GitHub Actions

[Workflow](.github/workflows/ci.yml) использует Ubuntu 24.04, Temurin 21 и Chromium из Playwright проекта. Файл `.gitlab-ci.yml` сохранён из исходного комплекта и не участвует в GitHub Actions.

| Событие | Режим |
|---|---|
| Pull request в `final-project` | `smoke` |
| Push в `final-project` или тег `final-full-*` | `full` |
| Тег `final-failure-*` | `failure` |

Чтобы получить два исхода на одном SHA, после локального коммита с workflow отправьте тег для отрицательного прогона. Команды ниже предназначены для PowerShell.

```powershell
$sha = git rev-parse HEAD
git push origin "${sha}:refs/tags/final-failure-$sha"
```

Дождитесь завершения задания `checks` в [Actions](https://github.com/RomoBomba/itmo-mts-software-testing/actions). Проверьте единственное падение `pipelineSignal` в XML и скачайте архив. Затем отправьте тот же коммит в ветку.

```powershell
git push origin final-project
```

Если ветка уже опубликована на этом SHA, запустите повторный полный прогон отдельным тегом `git push origin "${sha}:refs/tags/final-full-$sha"`. Для повторных демонстраций на том же SHA используйте новые имена тегов с теми же префиксами.

Шаг выгрузки запускается и при падении теста. Архив содержит `ci.properties` с SHA и ссылкой на запуск, а также результаты RunChecks. Срок хранения  14 дней. Для каждого исхода сохраните архив и прямой URL задания `checks`. Сбой установки зависимостей не подтверждает контролируемое падение.

## Ручной запуск и нагрузка

```powershell
mvn compile exec:java "-Dexec.mainClass=ru.mts.itmo.finalwork.App"
```

Откройте локальный магазин по адресу `http://127.0.0.1:8080`. Заказы хранятся в памяти H2 и исчезают при остановке приложения. Во втором терминале можно запустить ограниченный эксперимент.

```powershell
java tools/LoadProbe.java http://127.0.0.1:8080 100 2
```

Пять прогревочных запросов исключаются. Два потока выполняют суммарно до 100 запросов с паузой 100 мс после ответа. Результаты сохраняются в `artifacts/load_.../requests.csv` и `summary.properties`. В p95 входят ошибочные запросы. Эксперимент не определяет предельную пропускную способность.

Для прогона на `953436f` магазин запускался через Maven 3.9.6 командой `mvn -o compile exec:java "-Dexec.mainClass=ru.mts.itmo.finalwork.App"`. Режим `-o` использует уже загруженные зависимости. Для повторения эксперимента запустите магазин с пустой H2 и оставьте список заказов Алисы пустым. Оба потока читают этот список. Сохранены [CSV](evidence/load/requests.csv) и [сводка](evidence/load/summary.properties).
