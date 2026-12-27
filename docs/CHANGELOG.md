# Changelog

## [Unreleased] — 2026-12-27
### Architecture decisions
- Добавлена модель вычислений: base + level growth → rarity → word multiplier → flat bonuses.
- Конверсия определена как перенос доли исходного пакета с сохранением общего объёма по умолчанию.
- Описан baseline damage pipeline: attacker bonuses → penalties → conversion → target mitigation → block → shield → health.
- Разделены item profile и item instance; описаны роли и требования.
- Предложены generated/overrides/review data layers, namespace/category folders и merge priority.
- Описаны explicit API registration, scanner upsert и типизированные события.
- Предложен переносимый .mrpg character package с разделением character/world state.

### Documentation
- Проведён аудит текущего каркаса.
- Подтверждена цель: Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java toolchain 25.
- Подготовлены черновики SPEC.md, ARCHITECTURE.md, DECISIONS.md и обновлён ROADMAP.md.
- Уточнено, что SPEC v1.0 не может считаться frozen: исходные SPEC.md и ARCHITECTURE.md на main пусты.
- Подтверждённые решения отделены от исторических числовых предложений и открытых вопросов.

### Implementation status
- Репозиторий содержит начальный NeoForge bootstrap.
- RPG-механики, Scanner/Classifier, data loader, боевой pipeline и прогрессия ещё не реализованы.

## [0.4.0] — 2026-12-24 (historical entry; requires reconciliation)
- Историческая запись о таксономии аффиксов, угрозе и целевой версии 26.4/26.4.1 сохранена.
- Старое заявление SPEC v1.0 FROZEN снято до восстановления и согласования содержательной спецификации.

## Changelog policy
- Не обозначать проектную идею как реализованную.
- Не объявлять спецификацию frozen без подтверждения пользователя.
- Разделять изменения документации, API и runtime.
- Для breaking changes документировать миграции сохранений и схем datapack.
