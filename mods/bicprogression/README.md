# Born in Chaos Progression

Мод для **Minecraft 1.21.1** на **NeoForge 21.1.x** (Java 21). Делает прогрессию **Born in Chaos** линейной:
мобы открываются ярусами по дням мира, с каждым ярусом становятся сильнее, а боссы на поздних ярусах
ломают блоки, если не могут дойти до игрока. Сам Born in Chaos не меняется; без него мод ничего не делает.

Конфиг: `config/bicprogression-common.toml`. Команда `/bicprogression` показывает день, ярус и когда откроется следующий.

## Ярусы

День 1 это первый день мира (по часам верхнего мира, `/time query day` + 1).

| Ярус | С дня | Мобы |
|---|---|---|
| 1, слабые | 1 | Decrepit Skeleton, Decaying Zombie, Baby Skeleton, Baby Spider, Corpse Fly, Corpse Fish, Restless Spirit, Spirit of Chaos, Firelight, Spirit Guide Assistant, Mr. Pumpkin, Pumpkin Dunce, Diamond Termite |
| 2, обычные | 6 | Bonescaller, Bone Imp, Bloody Gadfly, Phantom Creeper, Siamese Skeletons, Skeleton Demoman, Zombie Fisherman, Barrel Zombie, Dread Hound, Thornshell Crab, Mrs Pumpkin, Spirit Guide |
| 3, опасные | 12 | Zombie Lumberjack, Zombie Clown, Door Knight, Scarlet Persecutor, Senor Pumpkin, Swarmer, Dark Vortex, Krampus Henchman |
| 4, элита | 20 | Zombie Bruiser, Skeleton Thrasher, Seared Spirit, Fallen Chaos Knight, Nightmare Stalker, Pumpkin Bruiser, Mother Spider, Glutton Fish |
| 5, боссы | 30 | Supreme Bonescaller, Dire Hound Leader, Lifestealer, Missioner, Sir Pumpkinhead, Krampus, Lord Pumpkinhead |

До своего дня моб не появляется сам: ни ночью, ни при генерации чанков, ни в патрулях и событиях.
Спавнеры, яйца, команды, мобы из структур и миньоны, которых призывают боссы, не блокируются.
Моб, которого нет ни в одном ярусе, не блокируется. Дни и списки: `[tiers]`.

Сезонные мобы (тыквы, Krampus) по-прежнему приходят только в свои ивенты Born in Chaos.

## Усиление

Каждый моб Born in Chaos, который появился в мире, получает надбавку по текущему ярусу мира
(на 1-м ярусе ничего, дальше за каждый ярус ещё раз): +15% здоровья, +10% урона, +1 брони,
+0.05 сопротивления отбрасыванию. На 5-м ярусе это +60% здоровья, +40% урона, +4 брони.
Надбавка сохраняется с мобом. Настройка: `[scaling]`.

## Ломание блоков

С 4-го яруса (`[blockBreaking] fromTier`) боссы, которые стоят на месте или не находят пути до цели
2 секунды, ломают по блоку в секунду: сначала блок между собой и целью, иначе блок перед собой
(выше, если цель выше). Только блоки твёрдостью до 5 (камень, дерево, железный блок да; обсидиан нет),
без блоков с содержимым (сундуки, печи, спавнеры) и без чёрного списка. Выключается правилом
`mobGriefing`.

Ломают: Lord Pumpkinhead (все формы и его конь), Supreme Bonescaller (обе фазы), Fallen Chaos Knight,
Lifestealer (обе формы), Missioner, Sir Pumpkinhead (все формы), Krampus, Dire Hound Leader.

## Сборка и тесты

`./gradlew build` собирает `build/libs/bicprogression-1.0.0.jar` (копия лежит в `dist/`).
Для `./gradlew runGameTestServer` положите в `run/mods/` jar-файлы Born in Chaos 1.7.6 и GeckoLib:
тесты проверяют ярусы, блокировку спавна, усиление и ломание блоков (с `mobGriefing` и без).
