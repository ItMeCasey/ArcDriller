// Self test only: copy to neoforge-26.3/run/modjs/server_scripts/arcdriller_check.js and run with -PmodjsJar.
ServerEvents.recipes(event => {
    event.custom({
        type: 'arcdriller:assembly',
        category: 'part',
        ingredients: [{ ingredient: 'minecraft:dirt', count: 1 }],
        result: { id: 'minecraft:diamond' }
    }).id('arctest:dirt')
    event.remove({ id: 'arcdriller:assembly/trigger_assembly' })
})
