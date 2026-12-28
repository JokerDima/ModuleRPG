# ModuleRPG — обзор проекта и руководство по чтению

**Актуальность:** 2026-12-28 — `main` `d3ebe070c9b1e2294337ed839b237b072feb7a12` (PR #37 merged).  
**Статус:** обзор концепции; нормативные правила и решения находятся в SPEC.md, DECISIONS.md и профильных документах.

## 1. Что строим

ModuleRPG — модульная Action-RPG-платформа для Minecraft. Цель — расширяемое ядро для модпаков: данные предметов и существ, характеристики, формулы, бой, лут, прогрессия и интеграции. Авторы сборок должны настраивать контент и баланс данными, не переписывая ядро.

## 2. Архитектурные слои

- **RPG Core:** типизированные определения, профили, instance state, вычисления, диагностика, persistence, network и API.
- **RPG Modules:** классы/навыки, профессии, улучшения, боссы, задания и дополнительный контент.
- **Integrations:** необязательные адаптеры к сторонним модам.

## 3. Серверная модель

Игровые правила сервер-авторитетны. В одиночной игре их исполняет Integrated Server; в мультиплеере — Dedicated Server. Это две среды запуска одной серверной логики, а не две независимые реализации игровых механик.

Клиент отвечает за ввод, интерфейс и отображение синхронизированного состояния. Он отправляет запрос на действие, но не присылает серверу готовый результат изменения предмета. Сервер проверяет запрос, применяет правила, выполняет транзакцию и публикует актуальное состояние.

**Статус реализации:** принцип серверной авторитетности уже присутствует в проектных решениях, но явный runtime entrypoint/guard и network synchronization/client projection для Item Instance State ещё не реализованы.

## 4. Модель предмета

- Minecraft Item — зарегистрированный тип.
- ItemStack — стек предметов и набор компонентов; не гарантирует уникальность физического экземпляра.
- RPG Definition/Profile — общие правила и базовые данные.
- Item Instance State — persistent типизированное состояние, прикреплённое к ItemStack.
- Unique Item Identity — отдельная модель, вводимая только при наличии конкретного требования и контракта дублирования.

Для изменения состояния одного предмета из стака сначала выделяется count=1. UUID не назначается каждому ItemStack по умолчанию.

## 5. Что реально реализовано на main

На базе PR #26–#37 присутствуют:

- Item Data Map → per-server immutable revisioned Item Profile snapshot и reload lifecycle;
- typed Item Definition IDs/model, validation result и structured diagnostics;
- persistent `modulerpg:item_instance_state` Data Component schema v1 со строгим integer Codec;
- controlled mutation одного предмета с проверкой отказов до изменения;
- safe inventory transaction: preflight, component-aware placement, full-capacity rejection и rollback attempt;
- GameTests для copy/split/compatibility, container BlockEntity serialization, player inventory transaction и drop/pickup;
- ручной dedicated-server save/stop/restart smoke для chest stack и player inventory stack.

Для PR #37 разработчик подтвердил `clean test` и `runGameTestServer`: обе команды завершились `BUILD SUCCESSFUL`; все 10 ModuleRPG GameTests получили PASSED. Framework сообщил `All 11 required tests passed`, включая один Minecraft default test.

Подробные evidence boundaries находятся в `AUDIT.md`, `TESTING.md` и `VERIFICATION.md`.

## 6. Что ещё не реализовано

- Network Codec/synchronization и client projection Item Instance State.
- Runtime server-authority entrypoint/guard для mutation и inventory transaction; низкоуровневые сервисы полагаются на вызывающую сторону.
- Schema migration и политика восстановления неизвестной будущей schema.
- Полный multi-source Data Pipeline, loader, Scanner/Classifier, generated/overrides/review и merge.
- Formula Engine и derived stats.
- Combat, loot, progression, предметные улучшения и UI.

Item level пока provisional test field и не влияет на gameplay/balance. Ручной dedicated restart smoke не является автоматизированным disk-persistence test; CI и production multiplayer deployment не подтверждены.

## 7. Приоритет дальнейшей работы

1. Реализовать server-authoritative mutation entrypoint и network synchronization/client projection на exact NeoForge 26.4.1.5-beta API.
2. Проверить один и тот же server-side path в Integrated Server и Dedicated Server.
3. Определить unknown/future schema policy; migration реализовать вместе с первой реальной schema v2.
4. Завершить M0 Data Pipeline и Entity Model.
5. После стабилизации M0 переходить к Formula Engine и комплексному балансировочному стенду.
6. Затем наращивать характеристики, бой, лут, прогрессию и контент.

При расхождениях приоритет имеют последнее прямое решение пользователя, DECISIONS.md и соответствующие нормативные документы. Baseline не считается подтверждённым решением автоматически.
