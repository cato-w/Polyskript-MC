// Example: this runs when the server starts.
console.log("PolySkript JS is ready.");

// Players can open this after startup with /psgui welcome.
gui.register(
  "welcome",
  "Welcome menu",
  3,
  [
    { slot: 11, item: "minecraft:emerald", count: 1, name: "A shiny hello" },
    { slot: 15, item: "minecraft:book", count: 1, name: "About this server" }
  ],
  (playerName, slot, button, action) => {
    console.log(`${playerName} clicked slot ${slot}; action=${action}; button=${button}`);
  },
  (playerName) => console.log(`${playerName} closed the menu`)
);
