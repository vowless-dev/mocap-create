# Mocap Plus - Create

Records [Create](https://modrinth.com/mod/create) trains and the players on them. The train drives like it did while recording, with the actors standing or sitting in the same place. Seats and other contraptions work too, but those have to be running during the playback.

**How to use it**
1. Install [Mocap Plus](https://modrinth.com/mod/mocap-plus), Create and this addon
2. Record with `/mocap record <name>` and stop with `/mocap stop`
3. Play it with `/mocap play <name>`

Only the server needs this addon. Recordings from before you installed it need to be redone.

If you only want the players without the train: `/mocap settings addons create replay_trains false`

## Building

Put the Mocap Plus and Create jars in `libs/neoforge`, the libraries from inside of Create in `libs/nested-neoforge` and run `gradlew build`. Each Minecraft version is on its own branch.
