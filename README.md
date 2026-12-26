# Mocap Plus - Create

Keeps actors on moving contraptions and trains of [Create](https://modrinth.com/mod/create) and lets them sit on seats. Trains drive like they did while recording, on the same tracks. Other contraptions don't get replayed, so they have to run during the playback. If one isn't moving, actors play where they were recorded.

If only actors should be played, disable `replay_trains` in the settings of Mocap Plus (in the menu, or `/mocap settings addons create replay_trains false`). They still keep their place on the train, wherever it is. It can also be different for each recording, with the modifier `addon_setting`.

Needs [Mocap Plus](https://modrinth.com/mod/mocap-plus) 1.5.4 or newer. Only needed on the server.

## Building

Put the Mocap Plus and Create jars in `libs/fabric` and `libs/neoforge` (with `-local` at the end of the name there), the libraries from inside of Create in `libs/nested` and `libs/nested-forge` and run `gradlew build`. Each Minecraft version is on its own branch.
