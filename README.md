# TSMPUnicorn (plugin propio)

Plugin simple para Paper/Purpur que hace lo que necesitas sin funciones premium:

- Cuando un jugador mata un **caballo**, hay chance configurable de dropear **Cuerno de Unicornio** (por defecto 10% + 5% por nivel de Looting).
- Comando para darte los ítems TSMP con nombre, lore y **CustomModelData** correctos (para que el resource pack los muestre).
- Habilidades básicas incluidas para los ítems RP (sin depender de activadores premium de ExecutableItems).

## Comando
`/tsmpunicorn give <jugador> <item> [cantidad]`

Items:
- Unicornio: `horn|sword|pickaxe|axe|shovel|hoe|helmet|chestplate|leggings|boots`
- RP: `llave|carta|kit|humo|daga|fragmento|waystone|caja`

Ejemplos:
- `/tsmpunicorn give Thais horn 1`
- `/tsmpunicorn give Thais kit 1`
- `/tsmpunicorn give Thais humo 2`

Permiso: `tsmpunicorn.give` (op por defecto)

## Habilidades incluidas
- **Kit Médico** (clic derecho): Regeneración + Absorción (cooldown 30s), consume 1.
- **Bomba de Humo** (clic derecho): humo + ceguera/lentitud a enemigos cercanos + invisibilidad breve (cooldown 20s), consume 1.
- **Caja de Suministros** (clic derecho): da pan, manzana dorada y antorchas, consume 1.
- **Runa de Waystone** (clic derecho): te teletransporta a tu cama/spawn (cooldown 60s).
- **Daga del Pacto** (al golpear): 25% de probabilidad de aplicar lentitud.
- **Llave Antigua / Carta Sellada / Fragmento de la Grieta**: objetos de misión/lore.

## Config (`plugins/TSMPUnicorn/config.yml`)
```yml
drop-chance: 0.10
looting-bonus-per-level: 0.05
require-player-kill: true
```

## Compilar
- GitHub Actions: sube esta carpeta como repo y ejecuta el workflow `Build TSMPUnicorn`.
- Local (Java 21 + Maven): `mvn clean package` → `target/tsmp-unicorn-1.0.0.jar`

## Nota texturas
Este plugin da el ítem con CMD/nombre correcto. Para ver las texturas custom necesitas el resource pack (TSMP-Java.zip / TSMP-Bedrock.mcpack + mapping de Geyser).
