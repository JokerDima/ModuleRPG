# ModuleRPG — обзор проекта и руководство по чтению

**Актуальность:** 2026-12-28 — main `9c3e2e45f5508e5923eb740a02ffd90ca7ae3874` (PR #33 merged).  
**Статус:** обзор концепции; нормативные правила и решения находятся в SPEC.md, DECISIONS.md и профильных документах.

## 1. Что строим

ModuleRPG — модульная Action-RPG-платформа для Minecraft. Цель — расширяемое ядро для модпаков: данные предметов и существ, характеристики, формулы, бой, лут, прогрессия и интеграции. Авторы сборок должны настраивать контент и баланс данными, не переписывая ядро.

## 2. Архитектурные слои

- **RPG Core:** типизированные определения, профили, instance state, вычисления, диагностика, persistence, network и API.
- **RPG Modules:** классы/навыки, профессии, улучшения, боссы, задания и дополнительный контент.
- **Integrations:** необязательные адаптеры к сторонним модам.

## 3. Модель предмета

- Minecraft Item — зарегистрированный тип.
- ItemStack — стек предметов и набор компонентов; не гарантирует уникальность физического экземпляра.
- RPG Definition/Profile — общие правила и базовые данные.
- Item Instance State — persistent типизированное состояние, прикреплённое к ItemStack.
- Unique Item Identity — отдельная модель, вводимая только при наличии конкретного требования и контракта дублирования.

Для изменения состояния одного предмета из стака сначала выделяется count=1. UUID не назначается каждому ItemStack по умолчанию.

## 4. Что реально реализовано на main

На базе PR #33 присутствуют:
- Item Data Map → per-server immutable revisioned Item Profile snapshot и reload lifecycle;
- typed Item Definition IDs/model, validation result и structured diagnostics;
- persistent `modulerpg:item_instance_state` Data Component schema v1;
- strict integer Codec;
- GameTests для copy/split/compatibility, container BlockEntity serialization/recreation и controlled single-item mutation.

Разработчик подтвердил для PR #33 `clean test` и `runGameTestServer`: обе команды завершились BUILD SUCCESSFUL; пять ModuleRPG GameTests получили PASSED. Точные границы доказательств приведены в `VERIFICATION.md` и `AUDIT.md`.

## 5. Что ещё не реализовано

Нет безопасной inventory transaction orchestration для размещения изменённого предмета и остатка; disk-backed restart persistence, network sync, migration и unique identity также не подтверждены. Не реализованы полный multi-source Data Pipeline, Scanner/Classifier, Formula Engine, combat, loot, progression и UI. Обычный dedicated `runServer` и CI не подтверждены.

Item level пока provisional test field и не влияет на gameplay/balance.

## 6. Баланс и игровой цикл

Баланс оценивается по полным сценариям: персонаж, билд, экипировка, способности, ресурсы, противник, сложность и окружение. Изолированная цифра оружия не является достаточным доказательством баланса. Подробные правила находятся в BALANCE.md и FORMULA_ENGINE.md.

## 7. Приоритет дальнейшей работы

1. Закрыть безопасную транзакционную границу изменения Item Instance State и тесты rollback/placement.
2. Отдельно проверить disk-backed world restart persistence и network synchronization.
3. Завершить M0 data contracts/pipeline и лишь затем переходить к Formula Engine и комплексному балансировочному стенду.
4. После этого наращивать модели сущностей, бой, лут, прогрессию и контент.

При расхождениях приоритет имеют последнее прямое решение пользователя, DECISIONS.md и соответствующие нормативные документы. Baseline не считается подтверждённым решением автоматически.
