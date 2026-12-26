# Mocap Plus - Create

Keeps actors on moving contraptions and trains of [Create](https://modrinth.com/mod/create) and lets them sit on seats. Contraptions and trains don't get replayed, so they have to run during the playback. If a contraption isn't moving, actors play where they were recorded.

Needs [Mocap Plus](https://modrinth.com/mod/mocap-plus). Only needed on the server.

## Building

Put the Mocap Plus and Create jars in `libs/fabric` and `libs/neoforge` (with `-local` at the end of the name there), the libraries from inside of Create in `libs/nested` and `libs/nested-forge` and run `gradlew build`. Each Minecraft version is on its own branch.
