# Scripting

ModJS and KubeJS are optional. Both see an `ArcDriller` global in startup and server scripts (`global.ArcDriller` for KubeJS,
through a helper file written once to `kubejs/startup_scripts/arcdriller.js`). KubeJS has no 26.3 build yet.

## Recipes

Assembly Table recipes are datapack JSON of type `arcdriller:assembly`, so datapacks and script recipe events add, change and
remove them. `category` is `part`, `assembly`, `drill` or `upgrade`; there can be at most six ingredients.

```js
ServerEvents.recipes(event => {
    event.remove({ id: 'arcdriller:assembly/copper_coil' })
    event.custom({
        type: 'arcdriller:assembly',
        category: 'part',
        ingredients: [{ ingredient: 'minecraft:copper_ingot', count: 4 }],
        result: { id: 'arcdriller:copper_coil', count: 1 }
    }).id('mypack:copper_coil')
})
```

## Events

`ArcDriller.on(name, event => ...)`. A reload drops the listeners of the scripts being reloaded.

| Name | When | `subject()` | `count()` |
|---|---|---|---|
| `built` | something is made on the Assembly Table | recipe id | items made |
| `upgraded` | a chip raises a drill's level | augment name | new level |
| `mined` | a drill breaks a cut | empty | blocks broken |

Every event has `name()`, `player()`, `dimension()`, `x()`, `y()`, `z()`. `mined` also has `drops()`, each with `item` and
`count`.

## Reads

| Call | Gives |
|---|---|
| `augments()` | each augment and its highest level |
| `statsFor({width: 4})` | `capacity`, `range`, `width`, `height`, `depth`, `fortune`, `energyPerBlock` for those levels |
| `heldDrill(playerName)` | the held drill's stats plus `energy`, `augments`, `safeMining`, `volume`, `filter`; null without a drill |
| `dockAt(dimension, x, y, z)` | a Charging Station's `energy`, `item`, `itemEnergy`, `itemCapacity`; null if there is none |
| `stationCapacity()` | FE a Charging Station holds |
| `generatorAt(dimension, x, y, z)` | an Arc Generator's `energy`, `capacity`, `rate`, `burning`; null if there is none |
