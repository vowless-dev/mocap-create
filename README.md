# Mocap Plus - Create

Records [Create](https://modrinth.com/mod/create) trains and the players on them. Also works with seats and other contraptions, but those have to be running during the playback.

`/mocap settings addons create replay_trains false` only plays the players, without moving the train.

Needs [Mocap Plus](https://modrinth.com/mod/mocap-plus) 1.5.4 or newer. Only needed on the server.

## Building

Put the Mocap Plus and Create jars in `libs/fabric` and `libs/neoforge` (with `-local` at the end of the name there), the libraries from inside of Create in `libs/nested` and `libs/nested-forge` and run `gradlew build`. Each Minecraft version is on its own branch.
